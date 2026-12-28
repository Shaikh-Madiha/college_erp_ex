package in.college.erp.modules.auth.controller;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.entity.AdminDepartment;
import in.college.erp.modules.academic.repository.AdminDepartmentRepository;
import in.college.erp.modules.auth.entity.Permission;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.PermissionRepository;
import in.college.erp.modules.auth.repository.RoleRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.entity.UserCollege;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.repository.UserCollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Tier 1 Platform Owner RBAC management endpoints.
 * Enables Super Admin to manage Tenant Admins, Department Admins, Faculty, Student accounts,
 * and role assignments across all institutions while preserving multi-tenant boundaries.
 */
@RestController
@RequestMapping("/api/v1/super-admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Super Admin - Users & Roles", description = "Platform owner endpoints for managing Tenant Admins, Admins, users, and RBAC roles.")
@SecurityRequirement(name = "BearerAuth")
public class SuperAdminUserController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final CollegeRepository collegeRepository;
    private final DepartmentRepository departmentRepository;
    private final AdminDepartmentRepository adminDepartmentRepository;
    private final UserCollegeRepository userCollegeRepository;
    private final PasswordEncoder passwordEncoder;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    private static final Set<String> CORE_ROLES = Set.of(
            "ROLE_SUPER_ADMIN", "ROLE_TENANT_ADMIN", "ROLE_ADMIN",
            "ROLE_DEPARTMENT_ADMIN", "ROLE_FACULTY", "ROLE_STUDENT"
    );

    @GetMapping("/roles")
    @Transactional(readOnly = true)
    @Operation(summary = "List RBAC roles", description = "Retrieve all active platform roles and permission counts.")
    public ResponseEntity<ApiResponse<List<RoleSummaryDto>>> listRoles() {
        List<RoleSummaryDto> roles = roleRepository.findAll().stream()
                .filter(r -> !r.isDeleted())
                .sorted(Comparator.comparing(Role::getName))
                .map(r -> RoleSummaryDto.builder()
                        .id(r.getId())
                        .publicId(r.getPublicId())
                        .name(r.getName())
                        .description(r.getDescription())
                        .permissionCount(r.getPermissions() != null ? r.getPermissions().size() : 0)
                        .permissionNames(r.getPermissions() != null
                                ? r.getPermissions().stream().map(Permission::getName).sorted().toList()
                                : List.of())
                        .build())
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(roles));
    }

    @GetMapping("/permissions")
    @Transactional(readOnly = true)
    @Operation(summary = "List RBAC permissions")
    public ResponseEntity<ApiResponse<List<String>>> listPermissions() {
        List<String> perms = permissionRepository.findAll().stream()
                .filter(p -> !p.isDeleted())
                .map(Permission::getName)
                .sorted()
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(perms));
    }

    @PostMapping("/roles")
    @Transactional
    @Operation(summary = "Create RBAC role", description = "Super Admin can add new platform roles with optional permissions.")
    public ResponseEntity<ApiResponse<RoleSummaryDto>> createRole(@Valid @RequestBody RoleUpsertRequest request) {
        String normalized = request.getName().trim().toUpperCase(Locale.ROOT);
        if (!normalized.startsWith("ROLE_")) {
            normalized = "ROLE_" + normalized;
        }
        normalized = normalized.replaceAll("[^A-Z0-9_]", "_");
        if (roleRepository.findByName(normalized).isPresent()) {
            throw new IllegalArgumentException("Role '" + normalized + "' already exists");
        }
        Set<Permission> permissions = resolvePermissions(request.getPermissionNames());
        Role role = Role.builder()
                .name(normalized)
                .description(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : normalized)
                .permissions(permissions)
                .build();
        role.setTenantId("default");
        Role saved = roleRepository.save(role);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ROLE")
                .action("CREATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId("default")
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Role created: " + saved.getName())
                .build());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(mapRole(saved), "Role created successfully"));
    }

    @PutMapping("/roles/{roleId}")
    @Transactional
    @Operation(summary = "Update RBAC role")
    public ResponseEntity<ApiResponse<RoleSummaryDto>> updateRole(
            @PathVariable Long roleId,
            @Valid @RequestBody RoleUpsertRequest request
    ) {
        Role role = roleRepository.findById(roleId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", roleId));
        if (StringUtils.hasText(request.getDescription())) {
            role.setDescription(request.getDescription().trim());
        }
        if (request.getPermissionNames() != null) {
            role.setPermissions(resolvePermissions(request.getPermissionNames()));
        }
        Role saved = roleRepository.save(role);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ROLE")
                .action("UPDATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId("default")
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Role updated: " + saved.getName())
                .build());
        return ResponseEntity.ok(ApiResponse.ok(mapRole(saved), "Role updated successfully"));
    }

    @DeleteMapping("/roles/{roleId}")
    @Transactional
    @Operation(summary = "Delete custom RBAC role")
    public ResponseEntity<ApiResponse<Void>> deleteRole(@PathVariable Long roleId) {
        Role role = roleRepository.findById(roleId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", roleId));
        if (CORE_ROLES.contains(role.getName().toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Core hierarchy roles cannot be deleted");
        }
        if (!userRepository.findByRoleName(role.getName()).isEmpty()) {
            throw new IllegalArgumentException("Cannot delete role while active users are assigned to it");
        }
        role.setDeleted(true);
        roleRepository.save(role);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ROLE")
                .action("DELETED")
                .entityId(role.getId())
                .entityPublicId(role.getPublicId())
                .tenantId("default")
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Role deleted: " + role.getName())
                .build());
        return ResponseEntity.ok(ApiResponse.message("Role deleted successfully"));
    }

    @GetMapping("/users")
    @Transactional(readOnly = true)
    @Operation(summary = "List platform users", description = "List active users across all institutions with optional role and college filters.")
    public ResponseEntity<ApiResponse<List<PlatformUserDto>>> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Long collegeId
    ) {
        String roleFilter = StringUtils.hasText(role) ? role.trim().toUpperCase(Locale.ROOT) : null;
        List<User> users = userRepository.findAll().stream()
                .filter(u -> !u.isDeleted())
                .filter(u -> collegeId == null || (u.getCollege() != null && collegeId.equals(u.getCollege().getId())))
                .filter(u -> roleFilter == null || (u.getRoles() != null && u.getRoles().stream()
                        .anyMatch(r -> roleFilter.equalsIgnoreCase(r.getName()))))
                .sorted(Comparator.comparing(User::getId))
                .toList();

        return ResponseEntity.ok(ApiResponse.ok(users.stream().map(this::mapUser).toList()));
    }

    @PostMapping("/users")
    @Transactional
    @Operation(summary = "Create platform user with role(s)", description = "Create a Tenant Admin, Dept Admin, Faculty, Student, or Super Admin account.")
    public ResponseEntity<ApiResponse<PlatformUserDto>> createUser(@Valid @RequestBody CreatePlatformUserRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username is already in use");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already in use");
        }

        Set<Role> assignedRoles = resolveRoles(request.getRoleNames());
        boolean isSuperAdminTarget = assignedRoles.stream().anyMatch(r -> "ROLE_SUPER_ADMIN".equals(r.getName()));

        College college = null;
        if (request.getCollegeId() != null) {
            college = collegeRepository.findByIdAndIsDeletedFalse(request.getCollegeId())
                    .orElseThrow(() -> new ResourceNotFoundException("College", "id", request.getCollegeId()));
        } else if (!isSuperAdminTarget) {
            throw new IllegalArgumentException("Please select an Institute / College for this role");
        }

        List<Department> assignedDepartments = resolveDepartments(request.getDepartmentIds(), college);
        boolean isDeptAdminTarget = assignedRoles.stream().anyMatch(r -> "ROLE_DEPARTMENT_ADMIN".equals(r.getName()));
        if (isDeptAdminTarget && assignedDepartments.size() != 1) {
            throw new IllegalArgumentException("A Department Admin must be assigned to exactly one department");
        }
        Department primaryDept = assignedDepartments.isEmpty() ? null : assignedDepartments.get(0);

        User user = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName().trim())
                .lastName(StringUtils.hasText(request.getLastName()) ? request.getLastName().trim() : null)
                .phoneNumber(StringUtils.hasText(request.getPhoneNumber()) ? request.getPhoneNumber().trim() : null)
                .college(college)
                .department(primaryDept)
                .roles(assignedRoles)
                .status("ACTIVE")
                .build();
        if (college != null) {
            user.setTenantId(college.getTenantId());
        } else {
            user.setTenantId("default");
        }

        User saved = userRepository.save(user);

        if (college != null && !userCollegeRepository.existsByUserIdAndCollegeId(saved.getId(), college.getId())) {
            userCollegeRepository.save(UserCollege.builder()
                    .user(saved)
                    .college(college)
                    .isPrimary(true)
                    .build());
        }

        for (Department dept : assignedDepartments) {
            adminDepartmentRepository.save(AdminDepartment.builder()
                    .user(saved)
                    .department(dept)
                    .tenantId(dept.getTenantId())
                    .build());
        }

        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("USER")
                .action("CREATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(saved.getTenantId())
                .collegeId(college != null ? college.getId() : null)
                .departmentId(primaryDept != null ? primaryDept.getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("User created: " + saved.getUsername())
                .build());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(mapUser(saved), "User account created successfully"));
    }

    @PutMapping("/users/{publicId}")
    @Transactional
    @Operation(summary = "Update platform user and roles")
    public ResponseEntity<ApiResponse<PlatformUserDto>> updateUser(
            @PathVariable UUID publicId,
            @Valid @RequestBody UpdatePlatformUserRequest request
    ) {
        User user = userRepository.findByPublicId(publicId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User", "publicId", publicId));

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!user.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already in use");
        }

        Set<Role> assignedRoles = resolveRoles(request.getRoleNames());
        boolean isSuperAdminTarget = assignedRoles.stream().anyMatch(r -> "ROLE_SUPER_ADMIN".equals(r.getName()));

        Long currentUserId = isolationService.getCurrentUserId();
        if (currentUserId != null && currentUserId.equals(user.getId()) && !isSuperAdminTarget) {
            throw new IllegalArgumentException("You cannot remove ROLE_SUPER_ADMIN from your own account");
        }

        College college = null;
        if (request.getCollegeId() != null) {
            college = collegeRepository.findByIdAndIsDeletedFalse(request.getCollegeId())
                    .orElseThrow(() -> new ResourceNotFoundException("College", "id", request.getCollegeId()));
        } else if (!isSuperAdminTarget) {
            throw new IllegalArgumentException("Please select an Institute / College for this role");
        }

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(StringUtils.hasText(request.getLastName()) ? request.getLastName().trim() : null);
        user.setEmail(email);
        user.setPhoneNumber(StringUtils.hasText(request.getPhoneNumber()) ? request.getPhoneNumber().trim() : null);
        user.setCollege(college);
        user.setTenantId(college != null ? college.getTenantId() : "default");
        user.setRoles(assignedRoles);

        if (StringUtils.hasText(request.getStatus())) {
            String nextStatus = request.getStatus().trim().toUpperCase(Locale.ROOT);
            if (currentUserId != null && currentUserId.equals(user.getId()) && !"ACTIVE".equals(nextStatus)) {
                throw new IllegalArgumentException("You cannot deactivate your own account");
            }
            user.setStatus(nextStatus);
        }

        if (StringUtils.hasText(request.getPassword())) {
            if (request.getPassword().length() < 12 || request.getPassword().length() > 72) {
                throw new IllegalArgumentException("Password must be between 12 and 72 characters");
            }
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        User saved = userRepository.save(user);

        if (college != null && !userCollegeRepository.existsByUserIdAndCollegeId(saved.getId(), college.getId())) {
            userCollegeRepository.save(UserCollege.builder()
                    .user(saved)
                    .college(college)
                    .isPrimary(true)
                    .build());
        }

        if (request.getDepartmentIds() != null) {
            List<Department> targetDepts = resolveDepartments(request.getDepartmentIds(), college);
            boolean isDeptAdminTarget = assignedRoles.stream().anyMatch(r -> "ROLE_DEPARTMENT_ADMIN".equals(r.getName()));
            if (isDeptAdminTarget && targetDepts.size() != 1) {
                throw new IllegalArgumentException("A Department Admin must be assigned to exactly one department");
            }
            adminDepartmentRepository.deleteByUserId(saved.getId());
            adminDepartmentRepository.flush();
            for (Department dept : targetDepts) {
                adminDepartmentRepository.save(AdminDepartment.builder()
                        .user(saved)
                        .department(dept)
                        .tenantId(dept.getTenantId())
                        .build());
            }
            saved.setDepartment(targetDepts.isEmpty() ? null : targetDepts.get(0));
            userRepository.save(saved);
        }

        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("USER")
                .action("UPDATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(saved.getTenantId())
                .collegeId(saved.getCollege() != null ? saved.getCollege().getId() : null)
                .departmentId(saved.getDepartment() != null ? saved.getDepartment().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("User updated: " + saved.getUsername())
                .build());

        return ResponseEntity.ok(ApiResponse.ok(mapUser(saved), "User account updated successfully"));
    }

    @DeleteMapping("/users/{publicId}")
    @Transactional
    @Operation(summary = "Remove platform user", description = "Soft-delete a user account and revoke department assignments.")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable UUID publicId) {
        User user = userRepository.findByPublicId(publicId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User", "publicId", publicId));

        Long currentUserId = isolationService.getCurrentUserId();
        if (currentUserId != null && currentUserId.equals(user.getId())) {
            throw new IllegalArgumentException("You cannot remove your own account");
        }

        boolean isSuperAdminTarget = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(r -> "ROLE_SUPER_ADMIN".equals(r.getName()));
        if (isSuperAdminTarget) {
            long activeSuperAdmins = userRepository.findByRoleName("ROLE_SUPER_ADMIN").size();
            if (activeSuperAdmins <= 1) {
                throw new IllegalArgumentException("Cannot remove the last active Super Admin account");
            }
        }

        adminDepartmentRepository.deleteByUserId(user.getId());
        user.setDeleted(true);
        user.setStatus("INACTIVE");
        userRepository.save(user);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("USER")
                .action("DELETED")
                .entityId(user.getId())
                .entityPublicId(user.getPublicId())
                .tenantId(user.getTenantId())
                .collegeId(user.getCollege() != null ? user.getCollege().getId() : null)
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("User removed: " + user.getUsername())
                .build());
        return ResponseEntity.ok(ApiResponse.message("User account removed successfully"));
    }

    private Set<Permission> resolvePermissions(List<String> permissionNames) {
        Set<Permission> result = new HashSet<>();
        if (permissionNames == null) return result;
        for (String rawName : permissionNames) {
            if (!StringUtils.hasText(rawName)) continue;
            permissionRepository.findByName(rawName.trim()).ifPresent(result::add);
        }
        return result;
    }

    private RoleSummaryDto mapRole(Role r) {
        return RoleSummaryDto.builder()
                .id(r.getId())
                .publicId(r.getPublicId())
                .name(r.getName())
                .description(r.getDescription())
                .permissionCount(r.getPermissions() != null ? r.getPermissions().size() : 0)
                .permissionNames(r.getPermissions() != null
                        ? r.getPermissions().stream().map(Permission::getName).sorted().toList()
                        : List.of())
                .build();
    }

    private Set<Role> resolveRoles(List<String> roleNames) {
        Set<Role> roles = new HashSet<>();
        for (String rawName : roleNames) {
            if (!StringUtils.hasText(rawName)) continue;
            String normalized = rawName.trim().toUpperCase(Locale.ROOT);
            Role role = roleRepository.findByName(normalized)
                    .orElseThrow(() -> new ResourceNotFoundException("Role", "name", normalized));
            roles.add(role);
        }
        if (roles.isEmpty()) {
            throw new IllegalArgumentException("At least one valid role is required");
        }
        return roles;
    }

    private List<Department> resolveDepartments(List<Long> departmentIds, College college) {
        List<Department> result = new ArrayList<>();
        if (departmentIds == null || departmentIds.isEmpty()) {
            return result;
        }
        if (college == null) {
            throw new IllegalArgumentException("Select an Institute / College before assigning departments");
        }
        for (Long deptId : departmentIds) {
            if (deptId == null) continue;
            Department dept = departmentRepository.findByIdAndIsDeletedFalse(deptId)
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", deptId));
            if (dept.getCollege() == null || !college.getId().equals(dept.getCollege().getId())) {
                throw new IllegalArgumentException("Department '" + dept.getCode() + "' does not belong to the selected institute");
            }
            if (result.stream().noneMatch(d -> d.getId().equals(dept.getId()))) {
                result.add(dept);
            }
        }
        return result;
    }

    private PlatformUserDto mapUser(User u) {
        List<DepartmentRefDto> assignedDepts = adminDepartmentRepository.findByUserId(u.getId()).stream()
                .map(ad -> DepartmentRefDto.builder()
                        .departmentId(ad.getDepartment().getId())
                        .departmentCode(ad.getDepartment().getCode())
                        .departmentName(ad.getDepartment().getName())
                        .build())
                .toList();

        return PlatformUserDto.builder()
                .id(u.getId())
                .publicId(u.getPublicId())
                .username(u.getUsername())
                .email(u.getEmail())
                .firstName(u.getFirstName())
                .lastName(u.getLastName())
                .phoneNumber(u.getPhoneNumber())
                .status(u.getStatus())
                .tenantId(u.getTenantId())
                .collegeId(u.getCollege() != null ? u.getCollege().getId() : null)
                .collegeCode(u.getCollege() != null ? u.getCollege().getCode() : null)
                .collegeName(u.getCollege() != null ? u.getCollege().getName() : null)
                .departmentId(u.getDepartment() != null ? u.getDepartment().getId() : (assignedDepts.isEmpty() ? null : assignedDepts.get(0).getDepartmentId()))
                .departmentCode(u.getDepartment() != null ? u.getDepartment().getCode() : (assignedDepts.isEmpty() ? null : assignedDepts.get(0).getDepartmentCode()))
                .departmentName(u.getDepartment() != null ? u.getDepartment().getName() : (assignedDepts.isEmpty() ? null : assignedDepts.get(0).getDepartmentName()))
                .roles(u.getRoles() != null
                        ? u.getRoles().stream().map(Role::getName).sorted().toList()
                        : List.of())
                .assignedDepartments(assignedDepts)
                .createdAt(u.getCreatedAt())
                .build();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RoleSummaryDto {
        private Long id;
        private UUID publicId;
        private String name;
        private String description;
        private int permissionCount;
        @Builder.Default
        private List<String> permissionNames = new ArrayList<>();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RoleUpsertRequest {
        private String name;
        private String description;
        private List<String> permissionNames;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DepartmentRefDto {
        private Long departmentId;
        private String departmentCode;
        private String departmentName;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlatformUserDto {
        private Long id;
        private UUID publicId;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String phoneNumber;
        private String status;
        private String tenantId;
        private Long collegeId;
        private String collegeCode;
        private String collegeName;
        private Long departmentId;
        private String departmentCode;
        private String departmentName;
        @Builder.Default
        private List<String> roles = new ArrayList<>();
        @Builder.Default
        private List<DepartmentRefDto> assignedDepartments = new ArrayList<>();
        private Instant createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreatePlatformUserRequest {
        @NotBlank @Size(min = 3, max = 100)
        private String username;
        @NotBlank @Email @Size(max = 255)
        private String email;
        @NotBlank @Size(min = 12, max = 72)
        private String password;
        @NotBlank @Size(max = 100)
        private String firstName;
        private String lastName;
        private String phoneNumber;
        private Long collegeId;
        @NotEmpty(message = "Select at least one role")
        private List<String> roleNames;
        private List<Long> departmentIds;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdatePlatformUserRequest {
        @NotBlank @Email @Size(max = 255)
        private String email;
        @NotBlank @Size(max = 100)
        private String firstName;
        private String lastName;
        private String phoneNumber;
        private String status;
        private String password;
        private Long collegeId;
        @NotEmpty(message = "Select at least one role")
        private List<String> roleNames;
        private List<Long> departmentIds;
    }
}
