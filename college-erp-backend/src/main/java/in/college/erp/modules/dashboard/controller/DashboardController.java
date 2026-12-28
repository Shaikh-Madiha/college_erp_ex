package in.college.erp.modules.dashboard.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.attendance.repository.AttendanceRecordRepository;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.dashboard.dto.DashboardStatsDto;
import in.college.erp.modules.exam.repository.CourseExamRepository;
import in.college.erp.modules.exam.repository.StudentExamMarkRepository;
import in.college.erp.modules.exam.repository.StudentSgpaRecordRepository;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.fees.repository.StudentFeeDueRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.auth.security.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Executive Dashboard & Analytics", description = "Endpoints for aggregated institutional KPI metrics.")
@SecurityRequirement(name = "BearerAuth")
public class DashboardController {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final CourseRepository courseRepository;
    private final StudentFeeDueRepository studentFeeDueRepository;
    private final StudentExamMarkRepository studentExamMarkRepository;
    private final CourseExamRepository courseExamRepository;
    private final StudentSgpaRecordRepository studentSgpaRecordRepository;
    private final AcademicYearRepository academicYearRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final DepartmentRepository departmentRepository;
    private final CollegeRepository collegeRepository;
    private final UserRepository userRepository;
    private final InstitutionIsolationService isolationService;

    @GetMapping("/platform-overview")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(readOnly = true)
    @Operation(summary = "Platform Super Admin Overview", description = "Returns connected platform-wide directory of colleges, tenant admins, department admins, faculty, and students.")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPlatformOverview() {
        List<College> colleges = collegeRepository.findAllByIsDeletedFalse();
        List<User> tenantAdmins = userRepository.findByRoleName("ROLE_TENANT_ADMIN");
        List<User> admins = userRepository.findByRoleName("ROLE_ADMIN");
        List<User> departmentAdmins = userRepository.findByRoleName("ROLE_DEPARTMENT_ADMIN");
        List<Faculty> facultyList = facultyRepository.searchFaculty(null, null, null, null, null, PageRequest.of(0, 100)).getContent();
        List<Student> studentList = studentRepository.searchStudents(null, null, null, null, null, null, PageRequest.of(0, 100)).getContent();

        long totalStudents = studentRepository.countByIsDeletedFalse();
        long totalFaculty = facultyRepository.countByIsDeletedFalse();
        long totalDepartments = departmentRepository.countByIsDeletedFalse();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalColleges", colleges.size());
        summary.put("totalTenantAdmins", tenantAdmins.size());
        summary.put("totalAdmins", admins.size());
        summary.put("totalDepartmentAdmins", departmentAdmins.size());
        summary.put("totalFaculty", totalFaculty);
        summary.put("totalStudents", totalStudents);
        summary.put("totalDepartments", totalDepartments);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("colleges", colleges.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("publicId", c.getPublicId());
            m.put("name", c.getName());
            m.put("code", c.getCode());
            m.put("tenantId", c.getTenantId());
            m.put("universityId", c.getUniversity() != null ? c.getUniversity().getId() : null);
            m.put("universityCode", c.getUniversity() != null ? c.getUniversity().getUniversityCode() : null);
            m.put("universityName", c.getUniversity() != null ? c.getUniversity().getUniversityName() : null);
            m.put("district", c.getDistrict());
            m.put("city", c.getCity());
            m.put("institutionType", c.getInstitutionType());
            m.put("status", c.getStatus() != null ? c.getStatus() : "ACTIVE");
            m.put("email", c.getEmail());
            m.put("departmentsCount", departmentRepository.countByCollegeIdAndIsDeletedFalse(c.getId()));
            m.put("facultyCount", facultyRepository.countByCollegeIdAndIsDeletedFalse(c.getId()));
            m.put("studentsCount", studentRepository.countByCollegeIdAndIsDeletedFalse(c.getId()));
            return m;
        }).toList());
        result.put("tenantAdmins", tenantAdmins.stream().map(this::mapUserSummary).toList());
        result.put("admins", admins.stream().map(this::mapUserSummary).toList());
        result.put("departmentAdmins", departmentAdmins.stream().map(this::mapUserSummary).toList());
        result.put("faculty", facultyList.stream().map(f -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("publicId", f.getPublicId());
            m.put("employeeId", f.getEmployeeId());
            m.put("name", (f.getFirstName() + (f.getLastName() != null ? " " + f.getLastName() : "")).trim());
            m.put("email", f.getEmail());
            m.put("designation", f.getDesignation());
            m.put("departmentName", f.getDepartment() != null ? f.getDepartment().getName() : null);
            m.put("collegeName", f.getCollege() != null ? f.getCollege().getName() : null);
            m.put("status", f.getStatus());
            return m;
        }).toList());
        result.put("students", studentList.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("publicId", s.getPublicId());
            m.put("enrolmentNo", s.getEnrolmentNo());
            m.put("rollNumber", s.getRollNumber());
            m.put("name", (s.getFirstName() + (s.getLastName() != null ? " " + s.getLastName() : "")).trim());
            m.put("email", s.getEmail());
            m.put("programName", s.getProgram() != null ? s.getProgram().getName() : null);
            m.put("currentSemester", s.getCurrentSemester());
            m.put("sectionName", s.getSection() != null ? s.getSection().getName() : null);
            m.put("collegeName", s.getCollege() != null ? s.getCollege().getName() : null);
            m.put("status", s.getStatus());
            return m;
        }).toList());

        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    private Map<String, Object> mapUserSummary(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("publicId", u.getPublicId());
        m.put("username", u.getUsername());
        m.put("name", ((u.getFirstName() != null ? u.getFirstName() : "") + (u.getLastName() != null ? " " + u.getLastName() : "")).trim());
        m.put("email", u.getEmail());
        m.put("status", u.getStatus());
        m.put("collegeId", u.getCollege() != null ? u.getCollege().getId() : null);
        m.put("collegeName", u.getCollege() != null ? u.getCollege().getName() : "All Institutions");
        m.put("departmentId", u.getDepartment() != null ? u.getDepartment().getId() : null);
        m.put("departmentName", u.getDepartment() != null ? u.getDepartment().getName() : null);
        m.put("roles", u.getRoles().stream().map(Role::getName).collect(Collectors.toList()));
        return m;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN')")
    @Operation(summary = "Get Dashboard Stats", description = "Returns aggregated metrics scoped to role, college, or department.")
    public ResponseEntity<ApiResponse<DashboardStatsDto>> getDashboardStats(
            @RequestParam(required = false) Long collegeId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        User currentUser = isolationService.getCurrentUser();
        boolean superAdmin = currentUser != null && isolationService.isSuperAdmin(currentUser);
        boolean deptAdminOnly = currentUser != null && isolationService.isDepartmentScopedOnly(currentUser);
        Long effectiveCollegeId = superAdmin
                ? collegeId
                : isolationService.resolveEffectiveCollegeId(collegeId);
        Long scopedDepartmentId = deptAdminOnly ? isolationService.resolveEffectiveDepartmentId(null) : null;

        long studentsCount = scopedDepartmentId != null
                ? studentRepository.countByDepartmentIdAndIsDeletedFalse(scopedDepartmentId)
                : (effectiveCollegeId == null
                    ? studentRepository.countByIsDeletedFalse()
                    : studentRepository.countByCollegeIdAndIsDeletedFalse(effectiveCollegeId));
        long facultyCount = scopedDepartmentId != null
                ? facultyRepository.countByDepartmentIdAndIsDeletedFalse(scopedDepartmentId)
                : (effectiveCollegeId == null
                    ? facultyRepository.countByIsDeletedFalse()
                    : facultyRepository.countByCollegeIdAndIsDeletedFalse(effectiveCollegeId));
        long coursesCount = scopedDepartmentId != null
                ? courseRepository.findByDepartmentIdAndIsDeletedFalse(scopedDepartmentId).size()
                : courseRepository.countActiveCoursesByCollege(effectiveCollegeId);
        long departmentsCount = scopedDepartmentId != null
                ? 1L
                : (effectiveCollegeId == null
                    ? departmentRepository.countByIsDeletedFalse()
                    : departmentRepository.countByCollegeIdAndIsDeletedFalse(effectiveCollegeId));

        BigDecimal feesCollected = effectiveCollegeId == null
                ? studentFeeDueRepository.sumTotalPaid()
                : studentFeeDueRepository.sumTotalPaidByCollege(effectiveCollegeId);
        if (feesCollected == null) feesCollected = BigDecimal.ZERO;

        BigDecimal feesPending = effectiveCollegeId == null
                ? studentFeeDueRepository.sumTotalDue()
                : studentFeeDueRepository.sumTotalDueByCollege(effectiveCollegeId);
        if (feesPending == null) feesPending = BigDecimal.ZERO;

        long overdueDues = effectiveCollegeId == null
                ? studentFeeDueRepository.countByStatusAndIsDeletedFalse("OVERDUE")
                : studentFeeDueRepository.countByStatusAndCollege("OVERDUE", effectiveCollegeId);
        long marksCount = studentExamMarkRepository.countActiveMarksByCollege(effectiveCollegeId);
        long examsCount = effectiveCollegeId == null
                ? courseExamRepository.countByIsDeletedFalse()
                : courseExamRepository.countByExamTerm_College_IdAndIsDeletedFalse(effectiveCollegeId);

        BigDecimal avgSgpa = studentSgpaRecordRepository.averageSgpaByCollege(effectiveCollegeId);
        if (avgSgpa == null) avgSgpa = BigDecimal.ZERO;
        avgSgpa = avgSgpa.setScale(2, RoundingMode.HALF_UP);

        String currentYear = effectiveCollegeId == null
                ? "All institutions"
                : academicYearRepository.findByCollegeIdAndIsCurrentTrueAndIsDeletedFalse(effectiveCollegeId)
                    .map(AcademicYear::getYearName)
                    .orElse("Not configured");

        Double attendanceRate = attendanceRecordRepository.attendanceRateByCollege(effectiveCollegeId);
        long shortageCount = attendanceRecordRepository.countStudentsWithAttendanceShortage(effectiveCollegeId);

        DashboardStatsDto stats = DashboardStatsDto.builder()
                .totalStudents(studentsCount)
                .totalFaculty(facultyCount)
                .totalCourses(coursesCount)
                .totalDepartments(departmentsCount)
                .attendanceRate(attendanceRate == null ? 0.0 : Math.round(attendanceRate * 10.0) / 10.0)
                .shortageCount(shortageCount)
                .overdueDues(overdueDues)
                .totalFeesCollected(feesCollected)
                .totalFeesPending(feesPending)
                .examsConducted(examsCount)
                .marksRecorded(marksCount)
                .averageSgpa(avgSgpa)
                .currentAcademicYear(currentYear)
                .build();

        return ResponseEntity.ok(ApiResponse.ok(stats));
    }
}
