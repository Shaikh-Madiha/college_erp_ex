package in.college.erp;

import in.college.erp.common.exception.InstitutionAccessDeniedException;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.entity.Semester;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.academic.repository.SemesterRepository;
import in.college.erp.modules.auth.entity.Permission;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.PermissionRepository;
import in.college.erp.modules.auth.repository.RoleRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.entity.UserCollege;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.repository.UserCollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class MultiInstitutionAndDatabaseFoundationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private ProgramRepository programRepository;

    @Autowired
    private AcademicYearRepository academicYearRepository;

    @Autowired
    private SemesterRepository semesterRepository;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private UserCollegeRepository userCollegeRepository;

    @Autowired
    private InstitutionIsolationService isolationService;

    @Nested
    @DisplayName("1. Academic Structure Traversal & Referential Integrity")
    class AcademicStructureTests {

        @Test
        @DisplayName("Should verify College -> Department -> Program -> Semester -> Section hierarchy")
        void testAcademicHierarchyTraversal() {
            // Find seeded engineering college
            College college = collegeRepository.findByCode("CX-ENG")
                    .orElseThrow(() -> new AssertionError("College CX-ENG not found"));
            assertNotNull(college.getId());
            assertNotNull(college.getPublicId());
            assertEquals("Code-X College of Engineering & Technology", college.getName());

            // Departments under CX-ENG
            List<Department> departments = departmentRepository.findByCollegeIdAndIsDeletedFalse(college.getId());
            assertFalse(departments.isEmpty(), "CX-ENG should have departments");
            Department cseDept = departments.stream()
                    .filter(d -> "CSE".equals(d.getCode()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("CSE department not found"));
            assertEquals(college.getId(), cseDept.getCollege().getId());

            // Programs under CSE Department
            List<Program> programs = programRepository.findByDepartmentIdAndIsDeletedFalse(cseDept.getId());
            assertFalse(programs.isEmpty(), "CSE should have programs");
            Program btechProg = programs.stream()
                    .filter(p -> "BTECH-CSE".equals(p.getCode()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("BTECH-CSE program not found"));
            assertEquals("UNDERGRADUATE", btechProg.getDegreeType());
            assertEquals(4, btechProg.getDurationYears());
            assertEquals(8, btechProg.getTotalSemesters());

            // Semesters under BTECH-CSE
            List<Semester> semesters = semesterRepository.findByProgramIdAndIsDeletedFalse(btechProg.getId());
            assertFalse(semesters.isEmpty(), "BTECH-CSE should have semesters");
            Semester sem1 = semesters.stream()
                    .filter(s -> s.getSemesterNumber() == 1)
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Semester 1 not found"));
            assertEquals("ODD", sem1.getTermType());
            assertNotNull(sem1.getAcademicYear());
            assertEquals("2026-2027", sem1.getAcademicYear().getYearName());

            // Sections under Semester 1
            List<Section> sections = sectionRepository.findBySemesterIdAndIsDeletedFalse(sem1.getId());
            assertFalse(sections.isEmpty(), "Semester 1 should have sections");
            assertTrue(sections.stream().anyMatch(s -> "Section A".equals(s.getName())));
        }

        @Test
        @DisplayName("Should enforce unique department code per college")
        void testUniqueDepartmentCodePerCollege() {
            College college = collegeRepository.findByCode("CX-ENG")
                    .orElseThrow(() -> new AssertionError("College CX-ENG not found"));

            Department duplicateDept = Department.builder()
                    .college(college)
                    .code("CSE") // Already exists in CX-ENG
                    .name("Duplicate Computer Science")
                    .build();

            assertThrows(DataIntegrityViolationException.class, () -> {
                departmentRepository.saveAndFlush(duplicateDept);
            });
        }
    }

    @Nested
    @DisplayName("2. User, Role and Permission Structure")
    class UserRolePermissionTests {

        @Test
        @DisplayName("Should verify User -> User Roles -> Roles -> Role Permissions -> Permissions mapping")
        void testPermissionStructureTraversal() {
            User admin = userRepository.findByUsername("admin")
                    .orElseThrow(() -> new AssertionError("Super admin user not found"));

            assertNotNull(admin.getPublicId());
            assertFalse(admin.getRoles().isEmpty(), "Admin must have assigned roles");

            Role superAdminRole = admin.getRoles().stream()
                    .filter(r -> "ROLE_SUPER_ADMIN".equals(r.getName()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("ROLE_SUPER_ADMIN not found"));

            assertFalse(superAdminRole.getPermissions().isEmpty(), "Super admin role must have permissions");

            // Verify granular permissions
            Set<Permission> permissions = superAdminRole.getPermissions();
            assertTrue(permissions.stream().anyMatch(p -> "ALL_PRIVILEGES".equals(p.getName())));
            assertTrue(permissions.stream().anyMatch(p -> "INSTITUTION_READ".equals(p.getName())));
            assertTrue(permissions.stream().anyMatch(p -> "DEPARTMENT_READ".equals(p.getName())));
            assertTrue(permissions.stream().anyMatch(p -> "PROGRAM_READ".equals(p.getName())));
            assertTrue(permissions.stream().anyMatch(p -> "SEMESTER_READ".equals(p.getName())));
        }

        @Test
        @DisplayName("Should support multiple roles per user")
        void testMultipleRolesPerUser() {
            User testUser = User.builder()
                    .username("multirole_tester_" + UUID.randomUUID().toString().substring(0, 8))
                    .email("multirole." + UUID.randomUUID().toString().substring(0, 8) + "@college.erp")
                    .passwordHash("$2a$12$dummyHashForTestingOnly123456789012345678901234567890")
                    .firstName("Multi")
                    .lastName("Role")
                    .status("ACTIVE")
                    .build();

            Role facultyRole = roleRepository.findByName("ROLE_FACULTY")
                    .orElseThrow(() -> new AssertionError("ROLE_FACULTY not found"));
            Role hodRole = roleRepository.findByName("ROLE_HOD")
                    .orElseThrow(() -> new AssertionError("ROLE_HOD not found"));

            testUser.addRole(facultyRole);
            testUser.addRole(hodRole);

            User saved = userRepository.saveAndFlush(testUser);
            assertNotNull(saved.getId());

            User reloaded = userRepository.findById(saved.getId())
                    .orElseThrow(() -> new AssertionError("Reloaded user not found"));
            assertEquals(2, reloaded.getRoles().size());
            assertTrue(reloaded.getRoles().stream().anyMatch(r -> "ROLE_FACULTY".equals(r.getName())));
            assertTrue(reloaded.getRoles().stream().anyMatch(r -> "ROLE_HOD".equals(r.getName())));
        }

        @Test
        @DisplayName("Should support multiple permissions per role")
        void testMultiplePermissionsPerRole() {
            Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                    .orElseThrow(() -> new AssertionError("ROLE_ADMIN not found"));

            assertFalse(adminRole.getPermissions().isEmpty());
            assertTrue(adminRole.getPermissions().size() >= 5, "ROLE_ADMIN should have multiple permissions");
        }

        @Test
        @DisplayName("Should enforce unique constraints on email and username")
        void testUniqueEmailConstraint() {
            User duplicateEmailUser = User.builder()
                    .username("unique_user_" + UUID.randomUUID().toString().substring(0, 8))
                    .email("admin@college.erp") // Already belongs to super admin
                    .passwordHash("hash")
                    .firstName("Test")
                    .status("ACTIVE")
                    .build();

            assertThrows(DataIntegrityViolationException.class, () -> {
                userRepository.saveAndFlush(duplicateEmailUser);
            });
        }
    }

    @Nested
    @DisplayName("3. Multi-Institution Isolation & Tenant Security")
    class MultiInstitutionIsolationTests {

        @Test
        @DisplayName("Should enforce tenant isolation: College A user cannot access College B")
        void testCrossCollegeIsolation() {
            College engCollege = collegeRepository.findByCode("CX-ENG")
                    .orElseThrow(() -> new AssertionError("CX-ENG not found"));
            College medCollege = collegeRepository.findByCode("CX-MED")
                    .orElseThrow(() -> new AssertionError("CX-MED not found"));

            User engAdmin = userRepository.findByUsername("admin_eng")
                    .orElseThrow(() -> new AssertionError("admin_eng not found"));
            User medAdmin = userRepository.findByUsername("admin_med")
                    .orElseThrow(() -> new AssertionError("admin_med not found"));

            // 1. Verify engAdmin has access to CX-ENG but NOT CX-MED
            assertTrue(isolationService.hasAccessToCollege(engAdmin.getId(), engCollege.getId()),
                    "Engineering admin must have access to Engineering college");
            assertFalse(isolationService.hasAccessToCollege(engAdmin.getId(), medCollege.getId()),
                    "Engineering admin MUST NOT have access to Medical college");

            // 2. Verify medAdmin has access to CX-MED but NOT CX-ENG
            assertTrue(isolationService.hasAccessToCollege(medAdmin.getId(), medCollege.getId()),
                    "Medical admin must have access to Medical college");
            assertFalse(isolationService.hasAccessToCollege(medAdmin.getId(), engCollege.getId()),
                    "Medical admin MUST NOT have access to Engineering college");

            // 3. Verify assertAccessToCollege throws exception on cross-institution attempt
            assertThrows(InstitutionAccessDeniedException.class, () -> {
                isolationService.assertAccessToCollege(engAdmin.getId(), medCollege.getId());
            });

            // 4. Verify scoped query: departments returned for CX-ENG belong ONLY to CX-ENG
            List<Department> engDepts = isolationService.getAuthorizedDepartments(engAdmin.getId(), engCollege.getId());
            assertFalse(engDepts.isEmpty());
            assertTrue(engDepts.stream().allMatch(d -> d.getCollege().getId().equals(engCollege.getId())));
        }

        @Test
        @DisplayName("Should grant Super Admin global cross-institution access")
        void testSuperAdminGlobalAccess() {
            College engCollege = collegeRepository.findByCode("CX-ENG")
                    .orElseThrow(() -> new AssertionError("CX-ENG not found"));
            College medCollege = collegeRepository.findByCode("CX-MED")
                    .orElseThrow(() -> new AssertionError("CX-MED not found"));

            User superAdmin = userRepository.findByUsername("admin")
                    .orElseThrow(() -> new AssertionError("Super admin not found"));

            assertTrue(isolationService.hasAccessToCollege(superAdmin.getId(), engCollege.getId()));
            assertTrue(isolationService.hasAccessToCollege(superAdmin.getId(), medCollege.getId()));

            List<Long> authorizedCollegeIds = isolationService.getAuthorizedCollegeIds(superAdmin.getId());
            assertTrue(authorizedCollegeIds.contains(engCollege.getId()));
            assertTrue(authorizedCollegeIds.contains(medCollege.getId()));
        }

        @Test
        @DisplayName("Should support multi-institution association via user_colleges junction table")
        void testMultiCollegeMembership() {
            College engCollege = collegeRepository.findByCode("CX-ENG")
                    .orElseThrow(() -> new AssertionError("CX-ENG not found"));
            College medCollege = collegeRepository.findByCode("CX-MED")
                    .orElseThrow(() -> new AssertionError("CX-MED not found"));

            // Create a visiting professor who belongs to CX-ENG primarily and CX-MED as visiting
            User visitingProf = User.builder()
                    .username("visiting_prof_" + UUID.randomUUID().toString().substring(0, 8))
                    .email("visiting." + UUID.randomUUID().toString().substring(0, 8) + "@college.erp")
                    .passwordHash("dummyHash")
                    .firstName("Visiting")
                    .lastName("Professor")
                    .status("ACTIVE")
                    .college(engCollege)
                    .build();

            User savedProf = userRepository.saveAndFlush(visitingProf);

            // Primary affiliation
            UserCollege primaryAffiliation = UserCollege.builder()
                    .user(savedProf)
                    .college(engCollege)
                    .isPrimary(true)
                    .build();
            userCollegeRepository.saveAndFlush(primaryAffiliation);

            // Secondary affiliation in CX-MED
            UserCollege visitingAffiliation = UserCollege.builder()
                    .user(savedProf)
                    .college(medCollege)
                    .isPrimary(false)
                    .build();
            userCollegeRepository.saveAndFlush(visitingAffiliation);

            // Verify access to both institutions
            assertTrue(isolationService.hasAccessToCollege(savedProf.getId(), engCollege.getId()));
            assertTrue(isolationService.hasAccessToCollege(savedProf.getId(), medCollege.getId()));

            List<Long> authorizedColleges = isolationService.getAuthorizedCollegeIds(savedProf.getId());
            assertEquals(2, authorizedColleges.size());
            assertTrue(authorizedColleges.contains(engCollege.getId()));
            assertTrue(authorizedColleges.contains(medCollege.getId()));
        }
    }
}
