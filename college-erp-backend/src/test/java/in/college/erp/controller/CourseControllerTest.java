package in.college.erp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.academic.dto.ProgramRequest;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.repository.ProgramRepository;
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

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class CourseControllerTest {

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

    private String engAdminToken;
    private String medAdminToken;
    private String studentToken;

    private Department engDept;
    private Department medDept;
    private Program engProgram;
    private Program medProgram;

    @BeforeEach
    void setUp() throws Exception {
        College engCollege = collegeRepository.findByCode("CX-ENG").orElseThrow();
        College medCollege = collegeRepository.findByCode("CX-MED").orElseThrow();

        engDept = departmentRepository.findByCollegeIdAndIsDeletedFalse(engCollege.getId()).get(0);
        medDept = departmentRepository.findByCollegeIdAndIsDeletedFalse(medCollege.getId()).get(0);

        engProgram = programRepository.findByDepartmentIdAndIsDeletedFalse(engDept.getId()).get(0);
        medProgram = programRepository.findByDepartmentIdAndIsDeletedFalse(medDept.getId()).get(0);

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

    @Test
    @DisplayName("1. GET /api/v1/courses unauthenticated -> 401")
    void testUnauthenticatedCoursesRejected() throws Exception {
        mockMvc.perform(get("/api/v1/courses"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("2. Student lacking COURSE_WRITE cannot create course -> 403 Forbidden")
    void testStudentCannotCreateCourse() throws Exception {
        ProgramRequest request = ProgramRequest.builder()
                .departmentId(engDept.getId())
                .code("MTECH-AI")
                .name("Master of Technology in AI")
                .degreeType("POSTGRADUATE")
                .durationYears(2)
                .totalSemesters(4)
                .build();

        mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("3. Authorized Admin can create course in their department")
    void testCreateCourseAuthorized() throws Exception {
        ProgramRequest request = ProgramRequest.builder()
                .departmentId(engDept.getId())
                .code("BTECH-IT-" + UUID.randomUUID().toString().substring(0, 4))
                .name("Bachelor of Technology in Information Technology")
                .degreeType("UNDERGRADUATE")
                .durationYears(4)
                .totalSemesters(8)
                .build();

        mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.code", is(request.getCode().toUpperCase())));
    }

    @Test
    @DisplayName("4. Cross-institution GET /api/v1/courses: Eng Admin cannot access Med College courses -> 403")
    void testCrossInstitutionGetCoursesRejected() throws Exception {
        mockMvc.perform(get("/api/v1/courses")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .param("departmentId", medDept.getId().toString()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("5. Cross-institution Update /api/v1/courses/{publicId}: Eng Admin cannot update Med course -> 403")
    void testCrossInstitutionUpdateCourseRejected() throws Exception {
        ProgramRequest updateReq = ProgramRequest.builder()
                .departmentId(medDept.getId())
                .code(medProgram.getCode())
                .name("Hacked MBBS Course")
                .degreeType("UNDERGRADUATE")
                .durationYears(5)
                .totalSemesters(10)
                .build();

        mockMvc.perform(put("/api/v1/courses/" + medProgram.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("6. Cross-institution Delete /api/v1/courses/{publicId}: Eng Admin cannot delete Med course -> 403")
    void testCrossInstitutionDeleteCourseRejected() throws Exception {
        mockMvc.perform(delete("/api/v1/courses/" + medProgram.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("7. Course validation error: blank fields and non-positive duration -> 400")
    void testCourseValidation() throws Exception {
        ProgramRequest invalid = ProgramRequest.builder()
                .departmentId(engDept.getId())
                .code("")
                .name("")
                .degreeType("")
                .durationYears(0)
                .totalSemesters(-1)
                .build();

        mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors.code", notNullValue()))
                .andExpect(jsonPath("$.errors.name", notNullValue()));
    }
}
