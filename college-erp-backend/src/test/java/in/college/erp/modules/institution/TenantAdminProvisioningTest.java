package in.college.erp.modules.institution;

import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.RoleRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.controller.TenantAdminController;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CampusRepository;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import in.college.erp.modules.student.repository.StudentRepository;
import in.college.erp.modules.academic.repository.AdminDepartmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantAdminProvisioningTest {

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
    @Mock private RealtimeEventService realtimeEventService;

    @InjectMocks private TenantAdminController controller;

    @Test
    void createsDepartmentAdminWhenDepartmentBelongsToRequestedCollege() {
        College college = college(41L, "tenant-a");
        Department department = department(71L, college);
        when(isolationService.resolveEffectiveCollegeId(41L)).thenReturn(41L);
        when(collegeRepository.findById(41L)).thenReturn(Optional.of(college));
        when(roleRepository.findByName("ROLE_DEPARTMENT_ADMIN"))
                .thenReturn(Optional.of(Role.builder().name("ROLE_DEPARTMENT_ADMIN").build()));
        when(departmentRepository.findById(71L)).thenReturn(Optional.of(department));
        when(passwordEncoder.encode("ValidPassword!123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(91L);
            return saved;
        });

        TenantAdminController.CreateAdminRequest request = request(41L, 71L);

        ResponseEntity<?> response = controller.createAdmin(request);

        assertEquals(201, response.getStatusCode().value());
    }

    @Test
    void rejectsDepartmentThatBelongsToAnotherCollege() {
        College selectedCollege = college(41L, "tenant-a");
        College otherCollege = college(42L, "tenant-a");
        Department department = department(72L, otherCollege);
        when(isolationService.resolveEffectiveCollegeId(41L)).thenReturn(41L);
        when(collegeRepository.findById(41L)).thenReturn(Optional.of(selectedCollege));
        when(roleRepository.findByName("ROLE_DEPARTMENT_ADMIN"))
                .thenReturn(Optional.of(Role.builder().name("ROLE_DEPARTMENT_ADMIN").build()));
        when(departmentRepository.findById(72L)).thenReturn(Optional.of(department));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> controller.createAdmin(request(41L, 72L)));

        assertEquals("Department does not belong to the selected institution", error.getMessage());
    }

    private static TenantAdminController.CreateAdminRequest request(Long collegeId, Long departmentId) {
        return TenantAdminController.CreateAdminRequest.builder()
                .collegeId(collegeId)
                .username("department.admin")
                .email("department.admin@example.edu")
                .password("ValidPassword!123")
                .firstName("Department")
                .lastName("Admin")
                .roleName("ROLE_DEPARTMENT_ADMIN")
                .departmentIds(java.util.List.of(departmentId))
                .build();
    }

    private static College college(Long id, String tenantId) {
        College college = College.builder().code("COL-" + id).name("College " + id).build();
        college.setId(id);
        college.setTenantId(tenantId);
        return college;
    }

    private static Department department(Long id, College college) {
        Department department = Department.builder()
                .college(college)
                .code("DEPT-" + id)
                .name("Department " + id)
                .build();
        department.setId(id);
        return department;
    }
}
