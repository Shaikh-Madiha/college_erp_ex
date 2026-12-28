package in.college.erp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.institution.dto.DepartmentRequest;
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
class DepartmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    private String superAdminToken;
    private String engAdminToken;
    private String medAdminToken;
    private String studentToken;

    private College engCollege;
    private College medCollege;
    private Department engDept;
    private Department medDept;

    @BeforeEach
    void setUp() throws Exception {
        engCollege = collegeRepository.findByCode("CX-ENG").orElseThrow();
        medCollege = collegeRepository.findByCode("CX-MED").orElseThrow();

        engDept = departmentRepository.findByCollegeIdAndIsDeletedFalse(engCollege.getId()).get(0);
        medDept = departmentRepository.findByCollegeIdAndIsDeletedFalse(medCollege.getId()).get(0);

        superAdminToken = obtainAccessToken("admin", "Admin@123456");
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
    @DisplayName("1. Unauthenticated request to /api/v1/departments should return 401")
    void testUnauthenticatedAccessRejected() throws Exception {
        mockMvc.perform(get("/api/v1/departments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("2. Student lacking DEPARTMENT_WRITE cannot create department -> 403 Forbidden")
    void testInsufficientPermissionToCreateDepartment() throws Exception {
        DepartmentRequest request = DepartmentRequest.builder()
                .collegeId(engCollege.getId())
                .code("NEW-DEPT")
                .name("New Department")
                .build();

        mockMvc.perform(post("/api/v1/departments")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("3. Authorized admin can create department in their institution")
    void testCreateDepartmentAuthorized() throws Exception {
        DepartmentRequest request = DepartmentRequest.builder()
                .collegeId(engCollege.getId())
                .code("ECE-" + UUID.randomUUID().toString().substring(0, 5))
                .name("Electronics and Communication Engineering")
                .build();

        mockMvc.perform(post("/api/v1/departments")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.code", is(request.getCode().toUpperCase())))
                .andExpect(jsonPath("$.data.collegeId", is(engCollege.getId().intValue())));
    }

    @Test
    @DisplayName("4. Cross-institution GET: Eng Admin cannot access Med College departments -> 403")
    void testCrossInstitutionGetRejected() throws Exception {
        // CX-ENG admin requests CX-MED college departments
        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .param("collegeId", medCollege.getId().toString()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("5. Cross-institution GET by ID: Eng Admin cannot fetch Med College department -> 403")
    void testCrossInstitutionGetByIdRejected() throws Exception {
        mockMvc.perform(get("/api/v1/departments/" + medDept.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("6. Cross-institution Update: Eng Admin cannot update Med College department -> 403")
    void testCrossInstitutionUpdateRejected() throws Exception {
        DepartmentRequest updateReq = DepartmentRequest.builder()
                .collegeId(medCollege.getId())
                .code(medDept.getCode())
                .name("Hacked Name Cross Institution")
                .build();

        mockMvc.perform(put("/api/v1/departments/" + medDept.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("7. Cross-institution Delete: Eng Admin cannot delete Med College department -> 403")
    void testCrossInstitutionDeleteRejected() throws Exception {
        mockMvc.perform(delete("/api/v1/departments/" + medDept.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("8. Super Admin has global cross-institution access to all colleges")
    void testSuperAdminGlobalAccess() throws Exception {
        // Super Admin queries Med College
        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + superAdminToken)
                        .param("collegeId", medCollege.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.content", not(empty())));
    }

    @Test
    @DisplayName("9. Validation error: blank code/name should return 400 with field errors")
    void testValidationFailure() throws Exception {
        DepartmentRequest invalidReq = DepartmentRequest.builder()
                .collegeId(engCollege.getId())
                .code("") // Blank
                .name("") // Blank
                .build();

        mockMvc.perform(post("/api/v1/departments")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Validation failed")))
                .andExpect(jsonPath("$.errors.code", notNullValue()))
                .andExpect(jsonPath("$.errors.name", notNullValue()));
    }

    @Test
    @DisplayName("10. Pagination: valid page/size returns PagedResponse, invalid size returns 400")
    void testPaginationHandling() throws Exception {
        // Valid pagination
        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .param("page", "0")
                        .param("size", "5")
                        .param("sortBy", "name")
                        .param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageNumber", is(0)))
                .andExpect(jsonPath("$.data.pageSize", is(5)))
                .andExpect(jsonPath("$.data.content", notNullValue()));

        // Invalid pagination size (0)
        mockMvc.perform(get("/api/v1/departments")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .param("page", "0")
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }
}
