package in.college.erp.modules.institution.service;

import in.college.erp.common.exception.InstitutionAccessDeniedException;
import in.college.erp.modules.academic.entity.AdminDepartment;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Semester;
import in.college.erp.modules.academic.repository.AdminDepartmentRepository;
import in.college.erp.modules.academic.repository.FacultyCourseAllocationRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SemesterRepository;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.entity.UserCollege;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.repository.UserCollegeRepository;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service enforcing 6-tier institutional, departmental, faculty-assignment,
 * and student-ownership boundaries.
 * Hierarchy: SUPER_ADMIN > TENANT_ADMIN > ADMIN > DEPARTMENT_ADMIN > FACULTY > STUDENT
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class InstitutionIsolationService {

    private final UserRepository userRepository;
    private final CollegeRepository collegeRepository;
    private final UserCollegeRepository userCollegeRepository;
    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final SemesterRepository semesterRepository;
    private final AdminDepartmentRepository adminDepartmentRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final FacultyCourseAllocationRepository allocationRepository;

    public Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails userDetails) {
            return userDetails.getId();
        }
        if (principal instanceof String username && !"anonymousUser".equalsIgnoreCase(username)) {
            return userRepository.findByUsername(username)
                    .map(User::getId)
                    .orElse(null);
        }
        return null;
    }

    public String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return "system";
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof CustomUserDetails userDetails) {
            return userDetails.getUsername();
        }
        if (principal instanceof String username && !"anonymousUser".equalsIgnoreCase(username)) {
            return username;
        }
        return "system";
    }

    public User getCurrentUser() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return null;
        }
        return userRepository.findByIdWithRolesAndPermissions(userId).orElse(null);
    }

    public Set<String> getRawRoleNames(User user) {
        if (user == null || user.getRoles() == null) {
            return Set.of();
        }
        return user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());
    }

    public boolean hasRawRole(User user, String roleName) {
        return getRawRoleNames(user).stream().anyMatch(r -> r.equalsIgnoreCase(roleName));
    }

    public boolean isSuperAdmin(User user) {
        return hasRawRole(user, "ROLE_SUPER_ADMIN");
    }

    public boolean isTenantAdmin(User user) {
        return hasRawRole(user, "ROLE_TENANT_ADMIN");
    }

    public boolean isCollegeAdmin(User user) {
        return hasRawRole(user, "ROLE_ADMIN");
    }

    public boolean isDepartmentAdmin(User user) {
        return hasRawRole(user, "ROLE_DEPARTMENT_ADMIN");
    }

    public boolean isFacultyRole(User user) {
        return hasRawRole(user, "ROLE_FACULTY");
    }

    public boolean isStudentRole(User user) {
        return hasRawRole(user, "ROLE_STUDENT");
    }

    public int getRoleTier(User user) {
        if (isSuperAdmin(user)) return 6;
        if (isTenantAdmin(user)) return 5;
        if (isCollegeAdmin(user)) return 4;
        if (isDepartmentAdmin(user)) return 3;
        if (isFacultyRole(user)) return 2;
        if (isStudentRole(user)) return 1;
        return 0;
    }

    public boolean isDepartmentScopedOnly(User user) {
        return user != null && getRoleTier(user) == 3;
    }

    public boolean isFacultyOnly(User user) {
        return user != null && getRoleTier(user) == 2;
    }

    public boolean isStudentOnly(User user) {
        return user != null && getRoleTier(user) == 1;
    }

    /**
     * Returns the assigned single department ID for a Department Admin,
     * or direct department ID for Faculty/Student. Returns null for college-wide+ tiers.
     */
    public Long resolveUserDepartmentId(User user) {
        if (user == null) {
            return null;
        }
        if (getRoleTier(user) >= 4) {
            return null;
        }
        if (user.getDepartment() != null) {
            return user.getDepartment().getId();
        }
        List<AdminDepartment> assignments = adminDepartmentRepository.findByUserId(user.getId());
        if (!assignments.isEmpty()) {
            return assignments.get(0).getDepartment().getId();
        }
        Faculty faculty = facultyRepository.findByUserId(user.getId()).orElse(null);
        if (faculty != null && faculty.getDepartment() != null) {
            return faculty.getDepartment().getId();
        }
        Student student = studentRepository.findByUserId(user.getId()).orElse(null);
        if (student != null && student.getDepartment() != null) {
            return student.getDepartment().getId();
        }
        return null;
    }

    /**
     * Resolves the effective departmentId for queries/writes.
     * - SUPER_ADMIN / TENANT_ADMIN / ADMIN: returns requestedDepartmentId as-is (after verifying college access).
     * - DEPARTMENT_ADMIN / FACULTY / STUDENT: forces their own assigned departmentId; rejects cross-department requests.
     */
    public Long resolveEffectiveDepartmentId(Long requestedDepartmentId) {
        User currentUser = getCurrentUser();
        if (currentUser == null || getRoleTier(currentUser) >= 4) {
            if (requestedDepartmentId != null) {
                Department dept = departmentRepository.findByIdAndIsDeletedFalse(requestedDepartmentId).orElse(null);
                if (dept != null && dept.getCollege() != null) {
                    validateCurrentUserAccessToCollege(dept.getCollege().getId());
                }
            }
            return requestedDepartmentId;
        }

        Long userDeptId = resolveUserDepartmentId(currentUser);
        if (userDeptId == null) {
            throw new AccessDeniedException("User is not assigned to a department");
        }
        if (requestedDepartmentId != null && !Objects.equals(requestedDepartmentId, userDeptId)) {
            throw new AccessDeniedException("Access denied: outside your assigned department scope");
        }
        return userDeptId;
    }

    public void validateCurrentUserAccessToDepartment(Long departmentId) {
        if (departmentId == null) {
            return;
        }
        Department dept = departmentRepository.findByIdAndIsDeletedFalse(departmentId)
                .orElseThrow(() -> new AccessDeniedException("Department is not accessible"));
        validateCurrentUserAccessToCollege(dept.getCollege().getId());

        User currentUser = getCurrentUser();
        if (currentUser != null && getRoleTier(currentUser) <= 3) {
            Long userDeptId = resolveUserDepartmentId(currentUser);
            if (userDeptId == null || !Objects.equals(userDeptId, departmentId)) {
                throw new AccessDeniedException("Access denied: department is outside your scope");
            }
        }
    }

    public Faculty getCurrentFacultyEntity() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return null;
        }
        return facultyRepository.findByUserId(userId).orElse(null);
    }

    public Student getCurrentStudentEntity() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return null;
        }
        return studentRepository.findByUserId(userId).orElse(null);
    }

    public List<Long> getFacultyAllocatedCourseIds(Long facultyId) {
        if (facultyId == null) return List.of();
        return allocationRepository.findByFacultyIdAndIsDeletedFalse(facultyId).stream()
                .map(a -> a.getCourse().getId())
                .distinct()
                .toList();
    }

    public List<Long> getFacultyAllocatedSectionIds(Long facultyId) {
        if (facultyId == null) return List.of();
        return allocationRepository.findByFacultyIdAndIsDeletedFalse(facultyId).stream()
                .filter(a -> a.getSection() != null)
                .map(a -> a.getSection().getId())
                .distinct()
                .toList();
    }

    /**
     * For faculty-only callers, enforces that the faculty member is assigned
     * to the given course (and section, if sectionId is provided).
     * Higher tiers (Dept Admin in same dept, Admin, Tenant Admin, Super Admin) pass.
     */
    public void assertFacultyAssignedToCourseSection(Long courseId, Long sectionId) {
        User currentUser = getCurrentUser();
        if (currentUser == null || !isFacultyOnly(currentUser)) {
            return;
        }
        Faculty faculty = facultyRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new AccessDeniedException("Faculty profile is not linked to this account"));
        boolean assigned = allocationRepository.findByFacultyIdAndIsDeletedFalse(faculty.getId()).stream()
                .anyMatch(a -> Objects.equals(a.getCourse().getId(), courseId)
                        && (sectionId == null || a.getSection() == null || Objects.equals(a.getSection().getId(), sectionId)));
        if (!assigned) {
            throw new AccessDeniedException("Faculty can only manage assigned courses and sections");
        }
    }

    /**
     * For faculty-only callers, enforces that the target student is in a section
     * allocated to this faculty member (or same department if allocated at course-wide level).
     */
    public void assertFacultyCanAccessStudent(Student student) {
        User currentUser = getCurrentUser();
        if (currentUser == null || !isFacultyOnly(currentUser)) {
            return;
        }
        Faculty faculty = facultyRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new AccessDeniedException("Faculty profile is not linked to this account"));
        var allocations = allocationRepository.findByFacultyIdAndIsDeletedFalse(faculty.getId());
        if (allocations.isEmpty()) {
            throw new AccessDeniedException("No classes are currently assigned to you");
        }
        Long studentSectionId = student.getSection() != null ? student.getSection().getId() : null;
        Long studentDeptId = student.getDepartment() != null ? student.getDepartment().getId() : null;
        boolean allowed = allocations.stream().anyMatch(a -> {
            if (a.getSection() != null && studentSectionId != null) {
                return Objects.equals(a.getSection().getId(), studentSectionId);
            }
            return a.getSection() == null
                    && a.getCourse() != null
                    && a.getCourse().getDepartment() != null
                    && Objects.equals(a.getCourse().getDepartment().getId(), studentDeptId);
        });
        if (!allowed) {
            throw new AccessDeniedException("Faculty can only view students assigned to their classes");
        }
    }

    public void validateCurrentUserAccessToCollege(Long collegeId) {
        if (collegeId == null) {
            return;
        }
        Long userId = getCurrentUserId();
        if (userId != null) {
            assertAccessToCollege(userId, collegeId);
        }
    }

    public Long resolveEffectiveCollegeId(Long requestedCollegeId) {
        if (requestedCollegeId != null) {
            validateCurrentUserAccessToCollege(requestedCollegeId);
            return requestedCollegeId;
        }
        Long userId = getCurrentUserId();
        if (userId != null) {
            User user = userRepository.findById(userId).orElse(null);
            if (user != null && user.getCollege() != null) {
                return user.getCollege().getId();
            }
            List<Long> authorized = getAuthorizedCollegeIds(userId);
            if (!authorized.isEmpty()) {
                return authorized.get(0);
            }
        }
        return collegeRepository.findAllByIsDeletedFalse().stream()
                .findFirst()
                .map(College::getId)
                .orElse(null);
    }

    public boolean hasAccessToCollege(Long userId, Long collegeId) {
        if (userId == null || collegeId == null) {
            return false;
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null || user.isDeleted() || !"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            return false;
        }

        if (isSuperAdmin(user)) {
            return true;
        }

        if (user.getCollege() != null && Objects.equals(user.getCollege().getId(), collegeId)) {
            return true;
        }

        if (isTenantAdmin(user) && user.getCollege() != null) {
            String tenantId = user.getCollege().getTenantId();
            boolean sameTenant = collegeRepository.findByIdAndIsDeletedFalse(collegeId)
                    .map(target -> Objects.equals(tenantId, target.getTenantId()))
                    .orElse(false);
            if (sameTenant) {
                return true;
            }
        }

        return userCollegeRepository.existsByUserIdAndCollegeId(userId, collegeId);
    }

    public void assertAccessToCollege(Long userId, Long collegeId) {
        if (!hasAccessToCollege(userId, collegeId)) {
            log.warn("Cross-institution access violation: User {} attempted to access College {}", userId, collegeId);
            throw new InstitutionAccessDeniedException(userId, collegeId);
        }
    }

    public List<Long> getAuthorizedCollegeIds(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        if (isSuperAdmin(user)) {
            return collegeRepository.findAllByIsDeletedFalse().stream()
                    .map(College::getId)
                    .collect(Collectors.toList());
        }

        if (isTenantAdmin(user) && user.getCollege() != null) {
            return collegeRepository.findByTenantTenantIdAndIsDeletedFalse(user.getCollege().getTenantId()).stream()
                    .map(College::getId)
                    .collect(Collectors.toList());
        }

        List<Long> ids = new ArrayList<>();
        if (user.getCollege() != null) {
            ids.add(user.getCollege().getId());
        }

        List<UserCollege> associations = userCollegeRepository.findByUserId(userId);
        for (UserCollege uc : associations) {
            if (!ids.contains(uc.getCollege().getId())) {
                ids.add(uc.getCollege().getId());
            }
        }

        return Collections.unmodifiableList(ids);
    }

    public List<Department> getAuthorizedDepartments(Long userId, Long collegeId) {
        assertAccessToCollege(userId, collegeId);
        User user = userRepository.findById(userId).orElse(null);
        List<Department> all = departmentRepository.findByCollegeIdAndIsDeletedFalse(collegeId);
        if (user != null && getRoleTier(user) <= 3) {
            Long deptId = resolveUserDepartmentId(user);
            return deptId == null ? List.of() : all.stream().filter(d -> Objects.equals(d.getId(), deptId)).toList();
        }
        return all;
    }

    public List<Program> getAuthorizedPrograms(Long userId, Long collegeId) {
        assertAccessToCollege(userId, collegeId);
        return programRepository.findByCollegeId(collegeId);
    }

    public List<Semester> getAuthorizedSemesters(Long userId, Long collegeId) {
        assertAccessToCollege(userId, collegeId);
        return semesterRepository.findByCollegeId(collegeId);
    }

    public List<User> getAuthorizedUsers(Long requestingUserId, Long collegeId) {
        assertAccessToCollege(requestingUserId, collegeId);
        return userRepository.findByCollegeIdAndIsDeletedFalse(collegeId);
    }
}
