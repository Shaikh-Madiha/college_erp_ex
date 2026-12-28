package in.college.erp.modules.institution.controller;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.entity.AdminDepartment;
import in.college.erp.modules.academic.repository.AdminDepartmentRepository;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.RoleRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CampusRepository;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import in.college.erp.modules.student.repository.StudentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/tenant-admin")
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Tag(name = "Tenant Administrator Management", description = "Endpoints for college-level administrators managing admins, departments, and academic scope.")
@SecurityRequirement(name = "BearerAuth")
public class TenantAdminController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CollegeRepository collegeRepository;
    private final DepartmentRepository departmentRepository;
    private final CampusRepository campusRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final AdminDepartmentRepository adminDepartmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasRole('ADMIN')")
    @Operation(summary = "Get Tenant Admin College Statistics", description = "Aggregates stats for the college.")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCollegeStats(@RequestParam(required = false) Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);

        College college = collegeRepository.findById(effectiveCollegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        Long currentUserId = isolationService.getCurrentUserId();
        User currentUser = currentUserId == null ? null : userRepository.findById(currentUserId).orElse(null);
        boolean isSuperAdmin = currentUser != null && isolationService.isSuperAdmin(currentUser);
        boolean isTenantAdmin = currentUser != null && currentUser.getRoles().stream()
                .anyMatch(r -> "ROLE_TENANT_ADMIN".equals(r.getName()));

        List<College> scopedColleges;
        String scopeLabel;
        if (isSuperAdmin) {
            scopedColleges = collegeRepository.findAllByIsDeletedFalse();
            scopeLabel = "All Platform Institutes";
        } else if (isTenantAdmin) {
            scopedColleges = collegeRepository.findByTenantTenantIdAndIsDeletedFalse(college.getTenantId());
            scopeLabel = "Tenant-Wide";
        } else {
            scopedColleges = List.of(college);
            scopeLabel = "Selected Institute";
        }

        long deptsCount = scopedColleges.stream()
                .mapToLong(c -> departmentRepository.countByCollegeIdAndIsDeletedFalse(c.getId())).sum();
        long campusesCount = scopedColleges.stream()
                .mapToLong(c -> campusRepository.findByCollegeIdAndIsDeletedFalse(c.getId()).size()).sum();
        long facultyCount = scopedColleges.stream()
                .mapToLong(c -> facultyRepository.countByCollegeIdAndIsDeletedFalse(c.getId())).sum();
        long studentsCount = scopedColleges.stream()
                .mapToLong(c -> studentRepository.countByCollegeIdAndIsDeletedFalse(c.getId())).sum();

        List<User> admins = scopedColleges.stream()
                .flatMap(c -> userRepository.findByCollegeIdAndIsDeletedFalse(c.getId()).stream())
                .filter(u -> u.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName())))
                .collect(Collectors.toMap(User::getId, u -> u, (first, ignored) -> first))
                .values().stream().toList();

        long selectedCollegeDepartments = departmentRepository.countByCollegeIdAndIsDeletedFalse(effectiveCollegeId);
        long selectedCollegeCampuses = campusRepository.findByCollegeIdAndIsDeletedFalse(effectiveCollegeId).size();
        long selectedCollegeFaculty = facultyRepository.countByCollegeIdAndIsDeletedFalse(effectiveCollegeId);
        long selectedCollegeStudents = studentRepository.countByCollegeIdAndIsDeletedFalse(effectiveCollegeId);
        long selectedCollegeAdmins = userRepository.findByCollegeIdAndIsDeletedFalse(effectiveCollegeId).stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName())))
                .count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("collegeId", college.getId());
        stats.put("collegeCode", college.getCode());
        stats.put("collegeName", college.getName());
        stats.put("tenantId", college.getTenantId());
        stats.put("scopeLabel", scopeLabel);
        stats.put("totalColleges", scopedColleges.size());
        stats.put("selectedCollegeDepartments", selectedCollegeDepartments);
        stats.put("selectedCollegeCampuses", selectedCollegeCampuses);
        stats.put("selectedCollegeFaculty", selectedCollegeFaculty);
        stats.put("selectedCollegeStudents", selectedCollegeStudents);
        stats.put("selectedCollegeAdmins", selectedCollegeAdmins);
        stats.put("totalAdmins", admins.size());
        stats.put("totalDepartments", deptsCount);
        stats.put("totalCampuses", campusesCount);
        stats.put("totalFaculty", facultyCount);
        stats.put("totalStudents", studentsCount);

        return ResponseEntity.ok(ApiResponse.ok(stats));
    }

    @GetMapping("/settings")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get College Academic Settings", description = "Retrieve institutional academic policies and session settings for the active college.")
    public ResponseEntity<ApiResponse<CollegeSettingsDto>> getCollegeSettings(
            @RequestParam(required = false) Long collegeId
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        if (effectiveCollegeId == null) {
            throw new ResourceNotFoundException("College not found");
        }
        College college = collegeRepository.findById(effectiveCollegeId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));
        return ResponseEntity.ok(ApiResponse.ok(mapSettings(college)));
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Update College Academic Settings", description = "Persist institutional attendance threshold, grading scale, submission policies, and active session.")
    public ResponseEntity<ApiResponse<CollegeSettingsDto>> updateCollegeSettings(
            @Valid @RequestBody UpdateCollegeSettingsRequest request
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        if (effectiveCollegeId == null) {
            throw new ResourceNotFoundException("College not found");
        }
        College college = collegeRepository.findById(effectiveCollegeId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        if (request.getCollegeName() != null && !request.getCollegeName().trim().isEmpty()) {
            college.setName(request.getCollegeName().trim());
        }
        college.setActiveAcademicSession(request.getActiveAcademicSession().trim());
        college.setAttendanceThreshold(request.getAttendanceMinimumThreshold());
        college.setGradingScale(request.getGradingScale().trim());
        college.setAllowLateSubmission(request.getAllowLateSubmission());
        college.setLateSubmissionPenaltyPercent(request.getLateSubmissionPenaltyPercent());
        college.setEnableOnlineExamProctoring(request.getEnableOnlineExamProctoring());

        College saved = collegeRepository.save(college);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("SETTINGS")
                .action("UPDATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(saved.getTenantId())
                .collegeId(saved.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("College settings updated: " + saved.getName())
                .build());
        return ResponseEntity.ok(ApiResponse.ok(mapSettings(saved), "Academic settings saved successfully"));
    }

    private CollegeSettingsDto mapSettings(College college) {
        return CollegeSettingsDto.builder()
                .collegeId(college.getId())
                .collegeCode(college.getCode())
                .collegeName(college.getName())
                .activeAcademicSession(college.getActiveAcademicSession() != null ? college.getActiveAcademicSession() : "2026-2027")
                .attendanceMinimumThreshold(college.getAttendanceThreshold() != null ? college.getAttendanceThreshold() : 75)
                .gradingScale(college.getGradingScale() != null ? college.getGradingScale() : "10_POINT_UGC")
                .allowLateSubmission(college.getAllowLateSubmission() == null || college.getAllowLateSubmission())
                .lateSubmissionPenaltyPercent(college.getLateSubmissionPenaltyPercent() != null ? college.getLateSubmissionPenaltyPercent() : 10)
                .enableOnlineExamProctoring(college.getEnableOnlineExamProctoring() == null || college.getEnableOnlineExamProctoring())
                .build();
    }

    @GetMapping("/admins")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "List College Admins & Department Admins", description = "Retrieve list of admins and department admins with assigned departments.")
    public ResponseEntity<ApiResponse<List<AdminUserDto>>> getAdmins(@RequestParam(required = false) Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);

        List<User> admins = userRepository.findByCollegeIdAndIsDeletedFalse(effectiveCollegeId)
                .stream().filter(u -> u.getRoles().stream().anyMatch(r ->
                        "ROLE_DEPARTMENT_ADMIN".equals(r.getName())
                                || "ROLE_ADMIN".equals(r.getName())
                                || "ROLE_TENANT_ADMIN".equals(r.getName())))
                .collect(Collectors.toList());

        List<AdminUserDto> dtos = admins.stream().map(u -> {
            List<AdminDepartment> assignments = adminDepartmentRepository.findByUserId(u.getId());
            List<AssignedDeptDto> depts = assignments.stream().map(a -> AssignedDeptDto.builder()
                    .departmentId(a.getDepartment().getId())
                    .departmentCode(a.getDepartment().getCode())
                    .departmentName(a.getDepartment().getName())
                    .build()).collect(Collectors.toList());

            return AdminUserDto.builder()
                    .id(u.getId())
                    .publicId(u.getPublicId())
                    .collegeId(u.getCollege() != null ? u.getCollege().getId() : null)
                    .username(u.getUsername())
                    .email(u.getEmail())
                    .firstName(u.getFirstName())
                    .lastName(u.getLastName())
                    .phoneNumber(u.getPhoneNumber())
                    .status(u.getStatus())
                    .roles(u.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                    .assignedDepartments(depts)
                    .build();
        }).collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    @PostMapping("/admins")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN')")
    @Transactional
    @Operation(summary = "Create Admin or Department Admin", description = "Tenant Admin/Super Admin can create ROLE_ADMIN or ROLE_DEPARTMENT_ADMIN. College Admin can create ROLE_DEPARTMENT_ADMIN (single department).")
    public ResponseEntity<ApiResponse<AdminUserDto>> createAdmin(@Valid @RequestBody CreateAdminRequest request) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        User caller = isolationService.getCurrentUser();
        boolean callerCanCreateCollegeAdmin = caller != null && (isolationService.isSuperAdmin(caller) || isolationService.isTenantAdmin(caller));

        String targetRoleName = (request.getRoleName() != null && !request.getRoleName().isBlank())
                ? request.getRoleName().trim().toUpperCase()
                : "ROLE_DEPARTMENT_ADMIN";
        if (!"ROLE_ADMIN".equals(targetRoleName) && !"ROLE_DEPARTMENT_ADMIN".equals(targetRoleName)) {
            throw new IllegalArgumentException("Only ROLE_ADMIN or ROLE_DEPARTMENT_ADMIN can be created here");
        }
        if ("ROLE_ADMIN".equals(targetRoleName) && !callerCanCreateCollegeAdmin) {
            throw new org.springframework.security.access.AccessDeniedException("Only Tenant Admin or Super Admin can create College Admins");
        }

        College college = collegeRepository.findById(effectiveCollegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        Role targetRole = roleRepository.findByName(targetRoleName)
                .orElseThrow(() -> new ResourceNotFoundException(targetRoleName + " not found"));

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username is already in use");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already in use");
        }

        List<Department> assignedDepartments = new ArrayList<>();
        if (request.getDepartmentIds() != null) {
            for (Long departmentId : request.getDepartmentIds()) {
                Department department = departmentRepository.findById(departmentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentId));
                if (!effectiveCollegeId.equals(department.getCollege().getId())) {
                    throw new IllegalArgumentException("Department does not belong to the selected institution");
                }
                if (assignedDepartments.stream().noneMatch(existing -> existing.getId().equals(department.getId()))) {
                    assignedDepartments.add(department);
                }
            }
        }
        if ("ROLE_DEPARTMENT_ADMIN".equals(targetRoleName) && assignedDepartments.size() != 1) {
            throw new IllegalArgumentException("A Department Admin must be assigned to exactly one department");
        }
        Department primaryDept = assignedDepartments.isEmpty() ? null : assignedDepartments.get(0);

        Set<Role> roles = new HashSet<>();
        roles.add(targetRole);

        User user = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phoneNumber(request.getPhoneNumber())
                .college(college)
                .department(primaryDept)
                .roles(roles)
                .status("ACTIVE")
                .build();
        user.setTenantId(college.getTenantId());

        User saved = userRepository.save(user);

        for (Department dept : assignedDepartments) {
            AdminDepartment ad = AdminDepartment.builder()
                    .user(saved)
                    .department(dept)
                    .tenantId(college.getTenantId())
                    .build();
            adminDepartmentRepository.save(ad);
        }

        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ADMIN")
                .action("CREATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(college.getTenantId())
                .collegeId(college.getId())
                .departmentId(primaryDept != null ? primaryDept.getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary(targetRoleName + " created: " + saved.getUsername())
                .build());

        AdminUserDto dto = AdminUserDto.builder()
                .id(saved.getId())
                .publicId(saved.getPublicId())
                .collegeId(saved.getCollege() != null ? saved.getCollege().getId() : null)
                .username(saved.getUsername())
                .email(saved.getEmail())
                .firstName(saved.getFirstName())
                .lastName(saved.getLastName())
                .phoneNumber(saved.getPhoneNumber())
                .status(saved.getStatus())
                .roles(saved.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                .assignedDepartments(assignedDepartments.stream().map(d -> AssignedDeptDto.builder()
                        .departmentId(d.getId())
                        .departmentCode(d.getCode())
                        .departmentName(d.getName())
                        .build()).collect(Collectors.toList()))
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto, "Admin account provisioned successfully"));
    }

    @PutMapping("/admins/{adminId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Update Department Admin", description = "Update department administrator profile, status, and department assignments.")
    public ResponseEntity<ApiResponse<AdminUserDto>> updateAdmin(
            @PathVariable Long adminId,
            @Valid @RequestBody UpdateAdminRequest request
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        Long currentUserId = isolationService.getCurrentUserId();
        User caller = currentUserId == null ? null : userRepository.findById(currentUserId).orElse(null);
        boolean callerIsSuperAdmin = caller != null && isolationService.isSuperAdmin(caller);
        boolean callerIsTenantAdmin = caller != null && caller.getRoles().stream()
                .anyMatch(r -> "ROLE_TENANT_ADMIN".equals(r.getName()));

        User user = userRepository.findById(adminId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        boolean targetIsHigherTier = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(r -> "ROLE_SUPER_ADMIN".equals(r.getName()) || "ROLE_TENANT_ADMIN".equals(r.getName()));
        if (!callerIsSuperAdmin && !callerIsTenantAdmin && targetIsHigherTier) {
            throw new IllegalArgumentException("Academic Admins can only manage Department Admin accounts");
        }

        boolean isManagedAdmin = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(r -> "ROLE_DEPARTMENT_ADMIN".equals(r.getName()) || "ROLE_ADMIN".equals(r.getName()) || "ROLE_TENANT_ADMIN".equals(r.getName()));
        if (!isManagedAdmin || user.getCollege() == null || !effectiveCollegeId.equals(user.getCollege().getId())) {
            throw new IllegalArgumentException("Admin does not belong to the selected institution");
        }
        boolean targetIsCollegeAdmin = user.getRoles() != null && user.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));
        if (!callerIsSuperAdmin && !callerIsTenantAdmin && targetIsCollegeAdmin) {
            throw new org.springframework.security.access.AccessDeniedException("College Admins can only manage Department Admin accounts");
        }

        String email = request.getEmail().trim().toLowerCase();
        if (!user.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already in use");
        }

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName() != null ? request.getLastName().trim() : null);
        user.setEmail(email);
        user.setPhoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber().trim() : null);
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            user.setStatus(request.getStatus().trim().toUpperCase());
        }
        User saved = userRepository.save(user);

        List<AdminDepartment> existingAssignments = adminDepartmentRepository.findByUserId(saved.getId());
        if (request.getDepartmentIds() != null) {
            if (request.getDepartmentIds().isEmpty()) {
                throw new IllegalArgumentException("A Department Admin must be assigned to at least one department");
            }
            List<Department> targetDepartments = new ArrayList<>();
            for (Long departmentId : request.getDepartmentIds()) {
                Department department = departmentRepository.findById(departmentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentId));
                if (!effectiveCollegeId.equals(department.getCollege().getId())) {
                    throw new IllegalArgumentException("Department does not belong to the selected institution");
                }
                if (targetDepartments.stream().noneMatch(d -> d.getId().equals(department.getId()))) {
                    targetDepartments.add(department);
                }
            }
            for (AdminDepartment existing : existingAssignments) {
                adminDepartmentRepository.deleteByUserIdAndDepartmentId(saved.getId(), existing.getDepartment().getId());
            }
            adminDepartmentRepository.flush();
            for (Department dept : targetDepartments) {
                adminDepartmentRepository.save(AdminDepartment.builder()
                        .user(saved)
                        .department(dept)
                        .tenantId(saved.getTenantId())
                        .build());
            }
            saved.setDepartment(targetDepartments.get(0));
            userRepository.save(saved);
            existingAssignments = adminDepartmentRepository.findByUserId(saved.getId());
        }

        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ADMIN")
                .action("UPDATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(saved.getTenantId())
                .collegeId(saved.getCollege() != null ? saved.getCollege().getId() : null)
                .departmentId(saved.getDepartment() != null ? saved.getDepartment().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Admin updated: " + saved.getUsername())
                .build());

        AdminUserDto dto = AdminUserDto.builder()
                .id(saved.getId())
                .publicId(saved.getPublicId())
                .username(saved.getUsername())
                .email(saved.getEmail())
                .firstName(saved.getFirstName())
                .lastName(saved.getLastName())
                .phoneNumber(saved.getPhoneNumber())
                .status(saved.getStatus())
                .roles(saved.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                .assignedDepartments(existingAssignments.stream().map(a -> AssignedDeptDto.builder()
                        .departmentId(a.getDepartment().getId())
                        .departmentCode(a.getDepartment().getCode())
                        .departmentName(a.getDepartment().getName())
                        .build()).collect(Collectors.toList()))
                .build();

        return ResponseEntity.ok(ApiResponse.ok(dto, "Admin account updated successfully"));
    }

    @DeleteMapping("/admins/{adminId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Remove Department Admin", description = "Soft-delete a department administrator account and remove department assignments.")
    public ResponseEntity<ApiResponse<Void>> deleteAdmin(
            @PathVariable Long adminId,
            @RequestParam(required = false) Long collegeId
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        Long currentUserId = isolationService.getCurrentUserId();
        if (currentUserId != null && currentUserId.equals(adminId)) {
            throw new IllegalArgumentException("You cannot remove your own administrator account");
        }
        User caller = currentUserId == null ? null : userRepository.findById(currentUserId).orElse(null);
        boolean callerIsSuperAdmin = caller != null && isolationService.isSuperAdmin(caller);
        boolean callerIsTenantAdmin = caller != null && caller.getRoles().stream()
                .anyMatch(r -> "ROLE_TENANT_ADMIN".equals(r.getName()));

        User user = userRepository.findById(adminId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        boolean isSuperAdmin = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(r -> "ROLE_SUPER_ADMIN".equals(r.getName()));
        if (isSuperAdmin) {
            throw new IllegalArgumentException("Super Admin accounts cannot be deleted here");
        }

        boolean isTenantAdmin = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(r -> "ROLE_TENANT_ADMIN".equals(r.getName()));
        if (!callerIsSuperAdmin && !callerIsTenantAdmin && isTenantAdmin) {
            throw new IllegalArgumentException("Academic Admins cannot remove Tenant Admin accounts");
        }

        boolean isManagedAdmin = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(r -> "ROLE_DEPARTMENT_ADMIN".equals(r.getName()) || "ROLE_ADMIN".equals(r.getName()) || "ROLE_TENANT_ADMIN".equals(r.getName()));
        if (!isManagedAdmin || user.getCollege() == null || !effectiveCollegeId.equals(user.getCollege().getId())) {
            throw new IllegalArgumentException("Admin does not belong to the selected institution");
        }
        boolean targetIsCollegeAdmin = user.getRoles() != null && user.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));
        if (!callerIsSuperAdmin && !callerIsTenantAdmin && targetIsCollegeAdmin) {
            throw new org.springframework.security.access.AccessDeniedException("College Admins can only manage Department Admin accounts");
        }

        adminDepartmentRepository.deleteByUserId(user.getId());
        user.setDeleted(true);
        user.setStatus("INACTIVE");
        userRepository.save(user);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ADMIN")
                .action("DELETED")
                .entityId(user.getId())
                .entityPublicId(user.getPublicId())
                .tenantId(user.getTenantId())
                .collegeId(user.getCollege() != null ? user.getCollege().getId() : null)
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Admin removed: " + user.getUsername())
                .build());

        return ResponseEntity.ok(ApiResponse.message("Admin account removed successfully"));
    }

    @PostMapping("/admins/{adminId}/assign-department")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Assign Admin to Department", description = "Delegate departmental authority to an administrator.")
    public ResponseEntity<ApiResponse<Void>> assignDepartment(
            @PathVariable Long adminId,
            @RequestParam Long departmentId,
            @RequestParam(required = false) Long collegeId
    ) {
        User user = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        Department dept = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        assertAdminAndDepartmentBelongToCollege(user, dept, effectiveCollegeId);

        adminDepartmentRepository.deleteByUserId(user.getId());
        adminDepartmentRepository.flush();
        adminDepartmentRepository.save(
                AdminDepartment.builder()
                        .user(user)
                        .department(dept)
                        .tenantId(user.getTenantId())
                        .build()
        );
        user.setDepartment(dept);
        userRepository.save(user);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ADMIN")
                .action("UPDATED")
                .entityId(user.getId())
                .entityPublicId(user.getPublicId())
                .tenantId(user.getTenantId())
                .collegeId(effectiveCollegeId)
                .departmentId(dept.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Department assigned to " + user.getUsername() + ": " + dept.getCode())
                .build());

        return ResponseEntity.ok(ApiResponse.message("Department assigned to administrator successfully"));
    }

    @DeleteMapping("/admins/{adminId}/assign-department/{departmentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasRole('ADMIN')")
    @Transactional
    @Operation(summary = "Unassign Department from Admin", description = "Revoke departmental authority from an admin.")
    public ResponseEntity<ApiResponse<Void>> unassignDepartment(
            @PathVariable Long adminId,
            @PathVariable Long departmentId,
            @RequestParam(required = false) Long collegeId
    ) {
        User user = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        Department dept = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        assertAdminAndDepartmentBelongToCollege(user, dept, effectiveCollegeId);
        adminDepartmentRepository.deleteByUserIdAndDepartmentId(adminId, departmentId);
        if (user.getDepartment() != null && departmentId.equals(user.getDepartment().getId())) {
            user.setDepartment(null);
            userRepository.save(user);
        }
        return ResponseEntity.ok(ApiResponse.message("Department assignment revoked successfully"));
    }

    private void assertAdminAndDepartmentBelongToCollege(User user, Department department, Long collegeId) {
        boolean isAdmin = user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> "ROLE_ADMIN".equals(role.getName()) || "ROLE_DEPARTMENT_ADMIN".equals(role.getName()));
        if (user.getCollege() == null || department.getCollege() == null
                || !isAdmin
                || !collegeId.equals(user.getCollege().getId())
                || !collegeId.equals(department.getCollege().getId())) {
            throw new IllegalArgumentException("Admin and department must belong to the selected institution");
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AdminUserDto {
        private Long id;
        private UUID publicId;
        private Long collegeId;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String phoneNumber;
        private String status;
        private Set<String> roles;
        @Builder.Default
        private List<AssignedDeptDto> assignedDepartments = new ArrayList<>();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssignedDeptDto {
        private Long departmentId;
        private String departmentCode;
        private String departmentName;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateAdminRequest {
        private Long collegeId;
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
        private String roleName;
        private List<Long> departmentIds;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateAdminRequest {
        private Long collegeId;
        @NotBlank @Email @Size(max = 255)
        private String email;
        @NotBlank @Size(max = 100)
        private String firstName;
        private String lastName;
        private String phoneNumber;
        private String status;
        private List<Long> departmentIds;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CollegeSettingsDto {
        private Long collegeId;
        private String collegeCode;
        private String collegeName;
        private String activeAcademicSession;
        private Integer attendanceMinimumThreshold;
        private String gradingScale;
        private Boolean allowLateSubmission;
        private Integer lateSubmissionPenaltyPercent;
        private Boolean enableOnlineExamProctoring;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateCollegeSettingsRequest {
        private Long collegeId;
        @Size(max = 255)
        private String collegeName;
        @NotBlank(message = "Active academic session is required")
        @Size(max = 50)
        private String activeAcademicSession;
        @NotNull
        @Min(50)
        @Max(100)
        private Integer attendanceMinimumThreshold;
        @NotBlank
        @Size(max = 40)
        private String gradingScale;
        @NotNull
        private Boolean allowLateSubmission;
        @NotNull
        @Min(0)
        @Max(100)
        private Integer lateSubmissionPenaltyPercent;
        @NotNull
        private Boolean enableOnlineExamProctoring;
    }
}
