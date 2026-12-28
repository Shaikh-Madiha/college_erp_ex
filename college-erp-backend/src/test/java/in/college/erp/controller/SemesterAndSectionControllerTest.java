package in.college.erp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.academic.dto.SectionRequest;
import in.college.erp.modules.academic.dto.SemesterRequest;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.entity.Semester;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.academic.repository.SemesterRepository;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class SemesterAndSectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private ProgramRepository programRepository;

    @Autowired
    private SemesterRepository semesterRepository;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private AcademicYearRepository academicYearRepository;

    private String engAdminToken;
    private String medAdminToken;
    private String studentToken;

    private Program engProgram;
    private Program medProgram;
    private Semester engSemester;
    private Semester medSemester;
    private Section engSection;
    private Section medSection;
    private AcademicYear academicYear;

    @BeforeEach
    void setUp() throws Exception {
        College engCollege = collegeRepository.findByCode("CX-ENG").orElseThrow();
        College medCollege = collegeRepository.findByCode("CX-MED").orElseThrow();

        Department engDept = departmentRepository.findByCollegeIdAndIsDeletedFalse(engCollege.getId()).get(0);
        Department medDept = departmentRepository.findByCollegeIdAndIsDeletedFalse(medCollege.getId()).get(0);

        engProgram = programRepository.findByDepartmentIdAndIsDeletedFalse(engDept.getId()).get(0);
        medProgram = programRepository.findByDepartmentIdAndIsDeletedFalse(medDept.getId()).get(0);

        engSemester = semesterRepository.findByProgramIdAndIsDeletedFalse(engProgram.getId()).get(0);
        medSemester = semesterRepository.findByProgramIdAndIsDeletedFalse(medProgram.getId()).get(0);

        engSection = sectionRepository.findBySemesterIdAndIsDeletedFalse(engSemester.getId()).get(0);
        medSection = sectionRepository.findBySemesterIdAndIsDeletedFalse(medSemester.getId()).get(0);

        academicYear = academicYearRepository.findByYearName("2026-2027").orElseThrow();

        engAdminToken = obtainAccessToken("admin_eng", "Admin@123456");
        medAdminToken = obtainAccessToken("admin_med", "Admin@123456");
        studentToken = obtainAccessToken("student_cse", "Admin@123456");
    }

    private String obtainAccessToken(String username, String password) throws Exception {
        LoginRequest login = new LoginRequest(username, password);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    // =========================================================================
    // SEMESTER TESTS
    // =========================================================================

    @Test
    @DisplayName("1. Student cannot create semester -> 403 Forbidden")
    void testStudentCannotCreateSemester() throws Exception {
        SemesterRequest request = SemesterRequest.builder()
                .programId(engProgram.getId())
                .academicYearId(academicYear.getId())
                .semesterNumber(7)
                .termType("ODD")
                .build();

        mockMvc.perform(post("/api/v1/semesters")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("2. Eng Admin cannot access Med College semesters -> 403")
    void testCrossInstitutionSemesterAccessRejected() throws Exception {
        mockMvc.perform(get("/api/v1/semesters/" + medSemester.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("3. Eng Admin cannot update Med College semester -> 403")
    void testCrossInstitutionSemesterUpdateRejected() throws Exception {
        SemesterRequest updateReq = SemesterRequest.builder()
                .programId(medProgram.getId())
                .academicYearId(academicYear.getId())
                .semesterNumber(medSemester.getSemesterNumber())
                .termType("EVEN")
                .build();

        mockMvc.perform(put("/api/v1/semesters/" + medSemester.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("4. Eng Admin cannot delete Med College semester -> 403")
    void testCrossInstitutionSemesterDeleteRejected() throws Exception {
        mockMvc.perform(delete("/api/v1/semesters/" + medSemester.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("5. Semester validation error: blank termType or negative semester -> 400")
    void testSemesterValidation() throws Exception {
        SemesterRequest invalid = SemesterRequest.builder()
                .programId(engProgram.getId())
                .academicYearId(academicYear.getId())
                .semesterNumber(-1)
                .termType("")
                .build();

        mockMvc.perform(post("/api/v1/semesters")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }

    // =========================================================================
    // SECTION TESTS
    // =========================================================================

    @Test
    @DisplayName("6. Student cannot create section -> 403 Forbidden")
    void testStudentCannotCreateSection() throws Exception {
        SectionRequest request = SectionRequest.builder()
                .semesterId(engSemester.getId())
                .name("Section C")
                .capacity(60)
                .build();

        mockMvc.perform(post("/api/v1/sections")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("7. Authorized Admin can create section in their semester")
    void testCreateSectionAuthorized() throws Exception {
        SectionRequest request = SectionRequest.builder()
                .semesterId(engSemester.getId())
                .name("Section X")
                .capacity(60)
                .build();

        mockMvc.perform(post("/api/v1/sections")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.name", is("SECTION X")));
    }

    @Test
    @DisplayName("8. Eng Admin cannot access Med College section -> 403")
    void testCrossInstitutionSectionAccessRejected() throws Exception {
        mockMvc.perform(get("/api/v1/sections/" + medSection.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("9. Eng Admin cannot update Med College section -> 403")
    void testCrossInstitutionSectionUpdateRejected() throws Exception {
        SectionRequest update = SectionRequest.builder()
                .semesterId(medSemester.getId())
                .name("Hacked Med Section")
                .capacity(50)
                .build();

        mockMvc.perform(put("/api/v1/sections/" + medSection.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("10. Eng Admin cannot delete Med College section -> 403")
    void testCrossInstitutionSectionDeleteRejected() throws Exception {
        mockMvc.perform(delete("/api/v1/sections/" + medSection.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("11. Section validation error: blank name or negative capacity -> 400")
    void testSectionValidation() throws Exception {
        SectionRequest invalid = SectionRequest.builder()
                .semesterId(engSemester.getId())
                .name("")
                .capacity(-10)
                .build();

        mockMvc.perform(post("/api/v1/sections")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }
}
