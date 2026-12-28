package in.college.erp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.institution.dto.CollegeRequest;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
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
class CollegeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CollegeRepository collegeRepository;

    private College engCollege;
    private College medCollege;

    private String superAdminToken;
    private String engAdminToken;
    private String medAdminToken;
    private String studentToken;

    @BeforeEach
    void setUp() throws Exception {
        engCollege = collegeRepository.findByCode("CX-ENG").orElseThrow();
        medCollege = collegeRepository.findByCode("CX-MED").orElseThrow();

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
    @DisplayName("1. Unauthenticated request to /api/v1/colleges returns 401")
    void testUnauthenticatedAccessRejected() throws Exception {
        mockMvc.perform(get("/api/v1/colleges"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("2. Scoped listing: Eng Admin only sees authorized colleges")
    void testScopedCollegesList() throws Exception {
        mockMvc.perform(get("/api/v1/colleges")
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data[*].code", hasItem("CX-ENG")))
                .andExpect(jsonPath("$.data[*].code", not(hasItem("CX-MED"))));
    }

    @Test
    @DisplayName("3. Cross-institution GET college by publicId: Eng Admin cannot fetch Med College -> 403")
    void testCrossInstitutionGetCollegeRejected() throws Exception {
        mockMvc.perform(get("/api/v1/colleges/" + medCollege.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("4. Cross-institution GET college by ID: Eng Admin cannot fetch Med College -> 403")
    void testCrossInstitutionGetCollegeByIdRejected() throws Exception {
        mockMvc.perform(get("/api/v1/colleges/id/" + medCollege.getId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("5. Cross-institution Update college: Eng Admin cannot update Med College -> 403")
    void testCrossInstitutionUpdateCollegeRejected() throws Exception {
        CollegeRequest updateReq = CollegeRequest.builder()
                .code(medCollege.getCode())
                .name("Hacked Medical College")
                .build();

        mockMvc.perform(put("/api/v1/colleges/" + medCollege.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("6. Regular Admin cannot delete college -> 403 Forbidden")
    void testAdminCannotDeleteCollege() throws Exception {
        mockMvc.perform(delete("/api/v1/colleges/" + engCollege.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("7. Super Admin has global cross-institution access to all colleges")
    void testSuperAdminGlobalAccess() throws Exception {
        mockMvc.perform(get("/api/v1/colleges/" + medCollege.getPublicId())
                        .header("Authorization", "Bearer " + superAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.code", is("CX-MED")));
    }

    @Test
    @DisplayName("8. College validation error: blank code/name returns 400")
    void testCollegeValidation() throws Exception {
        CollegeRequest invalid = CollegeRequest.builder()
                .code("")
                .name("")
                .build();

        mockMvc.perform(post("/api/v1/colleges")
                        .header("Authorization", "Bearer " + superAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors.code", notNullValue()))
                .andExpect(jsonPath("$.errors.name", notNullValue()));
    }
}
