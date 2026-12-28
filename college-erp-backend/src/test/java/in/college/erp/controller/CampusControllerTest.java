package in.college.erp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.institution.dto.CampusRequest;
import in.college.erp.modules.institution.entity.Campus;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CampusRepository;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class CampusControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private CampusRepository campusRepository;

    private College engCollege;
    private College medCollege;
    private Campus engCampus;
    private Campus medCampus;

    private String engAdminToken;
    private String medAdminToken;
    private String studentToken;

    @BeforeEach
    void setUp() throws Exception {
        engCollege = collegeRepository.findByCode("CX-ENG").orElseThrow();
        medCollege = collegeRepository.findByCode("CX-MED").orElseThrow();

        // Ensure each college has at least one campus for testing
        engCampus = campusRepository.findByCollegeIdAndIsDeletedFalse(engCollege.getId()).stream()
                .findFirst()
                .orElseGet(() -> {
                    Campus c = Campus.builder()
                            .college(engCollege)
                            .name("Engineering North Campus")
                            .location("North Block")
                            .build();
                    c.setTenantId(engCollege.getTenantId());
                    return campusRepository.saveAndFlush(c);
                });

        medCampus = campusRepository.findByCollegeIdAndIsDeletedFalse(medCollege.getId()).stream()
                .findFirst()
                .orElseGet(() -> {
                    Campus c = Campus.builder()
                            .college(medCollege)
                            .name("Medical Main Campus")
                            .location("Hospital Complex")
                            .build();
                    c.setTenantId(medCollege.getTenantId());
                    return campusRepository.saveAndFlush(c);
                });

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
    @DisplayName("1. Unauthenticated request to /api/v1/campuses returns 401")
    void testUnauthenticatedAccessRejected() throws Exception {
        mockMvc.perform(get("/api/v1/campuses"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("2. Student lacking INSTITUTION_WRITE cannot create campus -> 403 Forbidden")
    void testStudentCannotCreateCampus() throws Exception {
        CampusRequest request = CampusRequest.builder()
                .collegeId(engCollege.getId())
                .name("Unauthorized Campus")
                .location("Site B")
                .build();

        mockMvc.perform(post("/api/v1/campuses")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("3. Authorized Admin can create campus in their college")
    void testCreateCampusAuthorized() throws Exception {
        CampusRequest request = CampusRequest.builder()
                .collegeId(engCollege.getId())
                .name("South Campus - " + UUID.randomUUID().toString().substring(0, 4))
                .location("South Ring Road")
                .build();

        mockMvc.perform(post("/api/v1/campuses")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.name", is(request.getName())))
                .andExpect(jsonPath("$.data.collegeId", is(engCollege.getId().intValue())));
    }

    @Test
    @DisplayName("4. Cross-institution GET campuses: Eng Admin cannot access Med College campuses -> 403")
    void testCrossInstitutionGetCampusesRejected() throws Exception {
        mockMvc.perform(get("/api/v1/campuses")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .param("collegeId", medCollege.getId().toString()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("5. Cross-institution GET campus by publicId: Eng Admin cannot fetch Med campus -> 403")
    void testCrossInstitutionGetCampusByPublicIdRejected() throws Exception {
        mockMvc.perform(get("/api/v1/campuses/" + medCampus.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("6. Cross-institution Update campus: Eng Admin cannot update Med campus -> 403")
    void testCrossInstitutionUpdateCampusRejected() throws Exception {
        CampusRequest updateReq = CampusRequest.builder()
                .collegeId(medCollege.getId())
                .name("Hacked Med Campus")
                .location("City Center")
                .build();

        mockMvc.perform(put("/api/v1/campuses/" + medCampus.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("7. Cross-institution Delete campus: Eng Admin cannot delete Med campus -> 403")
    void testCrossInstitutionDeleteCampusRejected() throws Exception {
        mockMvc.perform(delete("/api/v1/campuses/" + medCampus.getPublicId())
                        .header("Authorization", "Bearer " + engAdminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("8. Validation error: blank campus name returns 400 with field errors")
    void testCampusValidation() throws Exception {
        CampusRequest invalid = CampusRequest.builder()
                .collegeId(engCollege.getId())
                .name("")
                .location("Somewhere")
                .build();

        mockMvc.perform(post("/api/v1/campuses")
                        .header("Authorization", "Bearer " + engAdminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors.name", notNullValue()));
    }

    @Test
    @DisplayName("9. JPA Composite Foreign Key: Campus correctly references College with matching tenant_id")
    void testCampusCompositeForeignKeyConsistency() {
        Campus campus = Campus.builder()
                .college(engCollege)
                .name("Tech Park Campus " + UUID.randomUUID().toString().substring(0, 4))
                .location("Tech Park, Sector 5")
                .build();

        Campus saved = campusRepository.saveAndFlush(campus);
        assertNotNull(saved.getId());
        assertEquals(engCollege.getTenantId(), saved.getTenantId(), "Campus tenantId must match College tenantId");

        // Verify entity loading via composite mapping
        Campus reloaded = campusRepository.findById(saved.getId()).orElseThrow();
        assertNotNull(reloaded.getCollege());
        assertEquals(engCollege.getId(), reloaded.getCollege().getId());
        assertEquals(engCollege.getTenantId(), reloaded.getCollege().getTenantId());
    }
}
