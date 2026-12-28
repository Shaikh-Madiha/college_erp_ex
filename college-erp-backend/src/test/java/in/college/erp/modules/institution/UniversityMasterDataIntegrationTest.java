package in.college.erp.modules.institution;

import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.dto.UniversityDto;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.entity.University;
import in.college.erp.modules.institution.entity.UniversityType;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.repository.TenantRepository;
import in.college.erp.modules.institution.repository.UniversityRepository;
import in.college.erp.modules.institution.service.UniversityService;
import in.college.erp.modules.student.repository.StudentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class UniversityMasterDataIntegrationTest {

    @Autowired
    private UniversityRepository universityRepository;

    @Autowired
    private UniversityService universityService;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private ProgramRepository programRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FacultyRepository facultyRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Test
    @DisplayName("Should contain verified Gujarat universities across STATE, CENTRAL, and PRIVATE types without creating tenants")
    void testGujaratUniversitiesAndTenantSeparation() {
        List<University> universities = universityRepository.findAllByIsActiveTrueOrderByUniversityNameAsc();
        assertTrue(universities.size() >= 17, "Expected at least 17 seeded Gujarat universities");

        University gtu = universityRepository.findByUniversityCode("GTU")
                .orElseThrow(() -> new AssertionError("GTU not found"));
        assertEquals(UniversityType.STATE, gtu.getUniversityType());
        assertEquals("Ahmedabad", gtu.getDistrict());
        assertEquals("Gujarat", gtu.getState());

        University cug = universityRepository.findByUniversityCode("CUG")
                .orElseThrow(() -> new AssertionError("CUG not found"));
        assertEquals(UniversityType.CENTRAL, cug.getUniversityType());

        University dau = universityRepository.findByUniversityCode("DAU")
                .orElseThrow(() -> new AssertionError("DAU not found"));
        assertEquals(UniversityType.PRIVATE, dau.getUniversityType());

        // Ensure universities did not auto-create tenants
        assertFalse(tenantRepository.existsById("GTU"));
        assertFalse(tenantRepository.existsById("gtu"));
        assertFalse(tenantRepository.existsById("gu"));
        assertFalse(tenantRepository.existsById("nu"));
    }

    @Test
    @DisplayName("Should verify GTU, GU, and NU university-to-college affiliations")
    void testUniversityToCollegeAffiliations() {
        List<College> gtuColleges = collegeRepository.findByUniversityUniversityCodeAndIsDeletedFalse("GTU");
        List<String> gtuCodes = gtuColleges.stream().map(College::getCode).toList();
        assertTrue(gtuCodes.containsAll(List.of("GJ-GTU-028", "GJ-GTU-017", "GJ-GTU-013")));
        assertTrue(gtuColleges.stream().allMatch(c -> "default".equals(c.getTenantId())));

        College bjmc = collegeRepository.findByCode("GJ-GU-BJMC")
                .orElseThrow(() -> new AssertionError("B.J. Medical College not found"));
        assertNotNull(bjmc.getUniversity());
        assertEquals("GU", bjmc.getUniversity().getUniversityCode());
        assertEquals("GOVERNMENT", bjmc.getInstitutionType());

        College nirmaIt = collegeRepository.findByCode("GJ-NU-IT")
                .orElseThrow(() -> new AssertionError("Institute of Technology, Nirma University not found"));
        assertNotNull(nirmaIt.getUniversity());
        assertEquals("NU", nirmaIt.getUniversity().getUniversityCode());
        assertEquals("CONSTITUENT", nirmaIt.getInstitutionType());
    }

    @Test
    @DisplayName("Should verify College -> Department -> Program hierarchy for Gujarat institutes")
    void testDepartmentsAndProgramsHierarchy() {
        College ldce = collegeRepository.findByCode("GJ-GTU-028")
                .orElseThrow(() -> new AssertionError("LDCE not found"));
        List<Department> ldceDepts = departmentRepository.findByCollegeIdAndIsDeletedFalse(ldce.getId());
        assertTrue(ldceDepts.stream().anyMatch(d -> "CE".equals(d.getCode())));
        assertTrue(ldceDepts.stream().anyMatch(d -> "IT".equals(d.getCode())));
        assertTrue(ldceDepts.stream().anyMatch(d -> "MCA".equals(d.getCode())));

        Department ceDept = departmentRepository.findByCollegeIdAndCode(ldce.getId(), "CE")
                .orElseThrow(() -> new AssertionError("LDCE CE department not found"));
        List<Program> cePrograms = programRepository.findByDepartmentIdAndIsDeletedFalse(ceDept.getId());
        assertTrue(cePrograms.stream().anyMatch(p -> "BE-CE".equals(p.getCode()) && p.getTotalSemesters() == 8));

        College bjmc = collegeRepository.findByCode("GJ-GU-BJMC")
                .orElseThrow(() -> new AssertionError("BJMC not found"));
        Department medDept = departmentRepository.findByCollegeIdAndCode(bjmc.getId(), "MED-GEN")
                .orElseThrow(() -> new AssertionError("BJMC General Medicine department not found"));
        List<Program> medPrograms = programRepository.findByDepartmentIdAndIsDeletedFalse(medDept.getId());
        assertTrue(medPrograms.stream().anyMatch(p -> "MBBS".equals(p.getCode()) && p.getTotalSemesters() == 10));
    }

    @Test
    @DisplayName("Should confirm legacy dummy users, faculty, and students are removed while super admin remains")
    void testLegacyDummyDataRemoved() {
        assertTrue(userRepository.findByEmail("admin@college.erp").isPresent());
        assertTrue(userRepository.findByEmail("admin.med@college.erp").isEmpty());
        assertTrue(userRepository.findByEmail("admin.eng@college.erp").isEmpty());
        assertTrue(userRepository.findByEmail("faculty.cse@college.erp").isEmpty());
        assertTrue(userRepository.findByEmail("student.cse@college.erp").isEmpty());
        assertTrue(userRepository.findByEmail("johndeo@college.erp").isEmpty());

        assertFalse(facultyRepository.existsByEmployeeId("FAC-CX-001"));
        assertFalse(facultyRepository.existsByEmployeeId("FAC-CX-002"));
        assertFalse(facultyRepository.existsByEmployeeId("FAC-CX-003"));

        assertFalse(studentRepository.existsByEnrolmentNo("ENR-2026-C01-P01-0001"));
        assertFalse(studentRepository.existsByEnrolmentNo("ENR-2026-CX-MED-0006"));
    }

    @Test
    @DisplayName("Should filter universities safely with null and populated filter parameters on PostgreSQL")
    void testUniversityServiceFilteringWithNullParams() {
        List<UniversityDto> all = universityService.getUniversities(null, null, null, false);
        assertTrue(all.size() >= 17);

        List<UniversityDto> activeOnly = universityService.getUniversities(null, null, null, true);
        assertTrue(activeOnly.size() >= 17);

        List<UniversityDto> stateInAhmedabad = universityService.getUniversities("gujarat", UniversityType.STATE, "ahmedabad", true);
        assertTrue(stateInAhmedabad.stream().anyMatch(u -> "GTU".equals(u.getUniversityCode())));
        assertTrue(stateInAhmedabad.stream().anyMatch(u -> "GU".equals(u.getUniversityCode())));
        assertTrue(stateInAhmedabad.stream().allMatch(u -> u.getUniversityType() == UniversityType.STATE));

        List<UniversityDto> central = universityService.getUniversities(null, UniversityType.CENTRAL, null, false);
        assertEquals(1, central.size());
        assertEquals("CUG", central.get(0).getUniversityCode());
    }
}
