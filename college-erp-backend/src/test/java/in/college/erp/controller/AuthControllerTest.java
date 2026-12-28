package in.college.erp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.auth.dto.request.RefreshTokenRequest;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.auth.security.JwtService;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("1. POST /api/v1/auth/login with valid credentials should succeed and return JWT tokens")
    void testLoginSuccess() throws Exception {
        LoginRequest request = new LoginRequest("admin", "Admin@123456");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(cookie().exists("refreshToken"))
                .andExpect(jsonPath("$.data.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.data.username", is("admin")));
    }

    @Test
    @DisplayName("2. POST /api/v1/auth/login with wrong password should return 401 Unauthorized")
    void testLoginInvalidCredentials() throws Exception {
        LoginRequest request = new LoginRequest("admin", "WrongPassword123!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Invalid username or password")));
    }

    @Test
    @DisplayName("3. GET /api/v1/auth/me without token should return 401 Unauthorized")
    void testGetCurrentUserUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("4. GET /api/v1/auth/me with valid Bearer token should return 200 OK and user profile")
    void testGetCurrentUserAuthenticated() throws Exception {
        LoginRequest request = new LoginRequest("admin_eng", "Admin@123456");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(responseBody).path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.username", is("admin_eng")))
                .andExpect(jsonPath("$.data.collegeCode", is("CX-ENG")))
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_ADMIN")));
    }

    @Test
    @DisplayName("5. POST /api/v1/auth/refresh rotates tokens successfully")
    void testRefreshTokenRotation() throws Exception {
        LoginRequest loginRequest = new LoginRequest("faculty_cse", "Admin@123456");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        jakarta.servlet.http.Cookie initialCookie = result.getResponse().getCookie("refreshToken");
        org.junit.jupiter.api.Assertions.assertNotNull(initialCookie);
        String initialRefreshToken = initialCookie.getValue();

        RefreshTokenRequest refreshReq = new RefreshTokenRequest(initialRefreshToken);

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andReturn();

        jakarta.servlet.http.Cookie rotatedCookie = refreshResult.getResponse().getCookie("refreshToken");
        org.junit.jupiter.api.Assertions.assertNotNull(rotatedCookie);
        org.junit.jupiter.api.Assertions.assertNotEquals(initialRefreshToken, rotatedCookie.getValue());
    }

    @Test
    @DisplayName("6. POST /api/v1/auth/logout blacklists token in Redis and revokes refresh token")
    void testLogoutAndRevokedTokenRejection() throws Exception {
        LoginRequest loginRequest = new LoginRequest("student_cse", "Admin@123456");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(responseBody).path("data").path("accessToken").asText();
        jakarta.servlet.http.Cookie refreshCookie = result.getResponse().getCookie("refreshToken");
        org.junit.jupiter.api.Assertions.assertNotNull(refreshCookie);
        String refreshToken = refreshCookie.getValue();

        // Logout
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Logged out successfully")));

        // Subsequent access with revoked access token should be rejected (401)
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("7. POST /api/v1/auth/login sets HttpOnly secure refresh token cookie")
    void testLoginSetsHttpOnlyCookie() throws Exception {
        LoginRequest request = new LoginRequest("admin", "Admin@123456");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"))
                .andExpect(header().string("Set-Cookie", containsString("refreshToken=")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("Path=/api/v1/auth")));
    }

    @Test
    @DisplayName("8. POST /api/v1/auth/refresh works via HttpOnly cookie without request body")
    void testRefreshTokenViaHttpOnlyCookie() throws Exception {
        LoginRequest loginRequest = new LoginRequest("faculty_cse", "Admin@123456");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        jakarta.servlet.http.Cookie refreshCookie = result.getResponse().getCookie("refreshToken");
        org.junit.jupiter.api.Assertions.assertNotNull(refreshCookie);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(header().string("Set-Cookie", containsString("refreshToken=")));
    }

    @Test
    @DisplayName("9. POST /api/v1/auth/logout clears HttpOnly refresh cookie")
    void testLogoutClearsHttpOnlyCookie() throws Exception {
        LoginRequest loginRequest = new LoginRequest("student_cse", "Admin@123456");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String accessToken = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
        jakarta.servlet.http.Cookie refreshCookie = result.getResponse().getCookie("refreshToken");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    @DisplayName("10. Invalid or malformed JWT access token should return 401 Unauthorized")
    void testInvalidJwtRejected() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }
}
