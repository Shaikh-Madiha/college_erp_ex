package in.college.erp.modules.institution;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.repository.AdminDepartmentRepository;
import in.college.erp.modules.auth.repository.RoleRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.controller.TenantAdminController;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CampusRepository;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.repository.StudentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantAdminSettingsTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private CollegeRepository collegeRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private CampusRepository campusRepository;
    @Mock private FacultyRepository facultyRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private AdminDepartmentRepository adminDepartmentRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private InstitutionIsolationService isolationService;

    @InjectMocks
    private TenantAdminController tenantAdminController;

    @Test
    @DisplayName("Should return college settings with defaults")
    void testGetCollegeSettings() {
        College college = College.builder()
                .code("CX-ENG")
                .name("CodeX College")
                .attendanceThreshold(80)
                .gradingScale("10_POINT_UGC")
                .allowLateSubmission(true)
                .lateSubmissionPenaltyPercent(15)
                .enableOnlineExamProctoring(true)
                .activeAcademicSession("2026-2027")
                .build();
        college.setId(1L);

        when(isolationService.resolveEffectiveCollegeId(1L)).thenReturn(1L);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));

        ResponseEntity<ApiResponse<TenantAdminController.CollegeSettingsDto>> response =
                tenantAdminController.getCollegeSettings(1L);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getData());
        assertEquals("CX-ENG", response.getBody().getData().getCollegeCode());
        assertEquals(80, response.getBody().getData().getAttendanceMinimumThreshold());
        assertEquals(15, response.getBody().getData().getLateSubmissionPenaltyPercent());
    }

    @Test
    @DisplayName("Should update and persist college settings")
    void testUpdateCollegeSettings() {
        College college = College.builder()
                .code("CX-ENG")
                .name("Old Name")
                .build();
        college.setId(1L);

        when(isolationService.resolveEffectiveCollegeId(1L)).thenReturn(1L);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));
        when(collegeRepository.save(any(College.class))).thenAnswer(inv -> inv.getArgument(0));

        TenantAdminController.UpdateCollegeSettingsRequest req =
                TenantAdminController.UpdateCollegeSettingsRequest.builder()
                        .collegeId(1L)
                        .collegeName("CodeX Engineering")
                        .activeAcademicSession("2027-2028")
                        .attendanceMinimumThreshold(85)
                        .gradingScale("4_POINT_GPA")
                        .allowLateSubmission(false)
                        .lateSubmissionPenaltyPercent(0)
                        .enableOnlineExamProctoring(true)
                        .build();

        ResponseEntity<ApiResponse<TenantAdminController.CollegeSettingsDto>> response =
                tenantAdminController.updateCollegeSettings(req);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        TenantAdminController.CollegeSettingsDto dto = response.getBody().getData();
        assertEquals("CodeX Engineering", dto.getCollegeName());
        assertEquals("2027-2028", dto.getActiveAcademicSession());
        assertEquals(85, dto.getAttendanceMinimumThreshold());
        assertEquals("4_POINT_GPA", dto.getGradingScale());
        assertFalse(dto.getAllowLateSubmission());
    }
}
