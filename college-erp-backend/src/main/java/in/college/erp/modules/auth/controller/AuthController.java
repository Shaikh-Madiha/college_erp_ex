package in.college.erp.modules.auth.controller;

import in.college.erp.common.exception.TokenRefreshException;
import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.auth.dto.request.ForgotPasswordRequest;
import in.college.erp.modules.auth.dto.request.GoogleLoginRequest;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.auth.dto.request.RefreshTokenRequest;
import in.college.erp.modules.auth.dto.request.RegisterRequest;
import in.college.erp.modules.auth.dto.request.ResetPasswordRequest;
import in.college.erp.modules.auth.dto.response.AuthResponse;
import in.college.erp.modules.auth.dto.response.UserProfileResponse;
import in.college.erp.modules.auth.entity.LoginHistory;
import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication & Authorization", description = "Endpoints for user login, token refresh, registration, and session lifecycle.")
public class AuthController {

    private static final String REFRESH_TOKEN_COOKIE_NAME = "refreshToken";
    private static final String SESSION_INDICATOR_COOKIE_NAME = "erp_session";
    private static final String AUTH_COOKIE_PATH = "/api/v1/auth";
    private static final long REFRESH_TOKEN_COOKIE_MAX_AGE_SECONDS = 7L * 24 * 60 * 60; // 7 days

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "User Authentication", description = "Authenticate using username or email along with password to obtain JWT access & refresh tokens.")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        AuthResponse response = authService.login(request, servletRequest);
        ResponseCookie cookie = buildRefreshTokenCookie(response.getRefreshToken(), REFRESH_TOKEN_COOKIE_MAX_AGE_SECONDS, servletRequest.isSecure());
        ResponseCookie sessionCookie = buildSessionIndicatorCookie("1", REFRESH_TOKEN_COOKIE_MAX_AGE_SECONDS, servletRequest.isSecure());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .header(HttpHeaders.SET_COOKIE, sessionCookie.toString())
                .body(ApiResponse.ok(response, "Login successful"));
    }

    @PostMapping("/google")
    @Operation(summary = "Google OAuth Sign-In", description = "Verify a Google Identity Services ID token and issue JWT access & refresh tokens for an existing active user.")
    public ResponseEntity<ApiResponse<AuthResponse>> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request,
            HttpServletRequest servletRequest
    ) {
        AuthResponse response = authService.googleLogin(request, servletRequest);
        ResponseCookie cookie = buildRefreshTokenCookie(response.getRefreshToken(), REFRESH_TOKEN_COOKIE_MAX_AGE_SECONDS, servletRequest.isSecure());
        ResponseCookie sessionCookie = buildSessionIndicatorCookie("1", REFRESH_TOKEN_COOKIE_MAX_AGE_SECONDS, servletRequest.isSecure());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .header(HttpHeaders.SET_COOKIE, sessionCookie.toString())
                .body(ApiResponse.ok(response, "Google sign-in successful"));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh Access Token", description = "Exchange a valid refresh token for a newly rotated refresh token and fresh access token.")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @RequestBody(required = false) RefreshTokenRequest request,
            @CookieValue(name = REFRESH_TOKEN_COOKIE_NAME, required = false) String cookieRefreshToken,
            HttpServletRequest servletRequest
    ) {
        String tokenToUse = (request != null && StringUtils.hasText(request.getRefreshToken()))
                ? request.getRefreshToken().trim()
                : cookieRefreshToken;

        if (!StringUtils.hasText(tokenToUse)) {
            throw new TokenRefreshException("Refresh token is required");
        }

        AuthResponse response = authService.refreshToken(new RefreshTokenRequest(tokenToUse));
        ResponseCookie cookie = buildRefreshTokenCookie(response.getRefreshToken(), REFRESH_TOKEN_COOKIE_MAX_AGE_SECONDS, servletRequest.isSecure());
        ResponseCookie sessionCookie = buildSessionIndicatorCookie("1", REFRESH_TOKEN_COOKIE_MAX_AGE_SECONDS, servletRequest.isSecure());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .header(HttpHeaders.SET_COOKIE, sessionCookie.toString())
                .body(ApiResponse.ok(response, "Token refreshed successfully"));
    }

    @PostMapping("/logout")
    @Operation(summary = "User Logout", description = "Revoke refresh token and invalidate current access token via Redis blacklist.")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) RefreshTokenRequest request,
            @CookieValue(name = REFRESH_TOKEN_COOKIE_NAME, required = false) String cookieRefreshToken,
            HttpServletRequest servletRequest
    ) {
        String refreshTokenStr = (request != null && StringUtils.hasText(request.getRefreshToken()))
                ? request.getRefreshToken().trim()
                : cookieRefreshToken;

        authService.logout(authHeader, refreshTokenStr);
        ResponseCookie cookie = buildRefreshTokenCookie("", 0, servletRequest.isSecure());
        ResponseCookie sessionCookie = buildSessionIndicatorCookie("", 0, servletRequest.isSecure());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .header(HttpHeaders.SET_COOKIE, sessionCookie.toString())
                .body(ApiResponse.message("Logged out successfully"));
    }

    @GetMapping("/me")
    @Operation(summary = "Current User Profile", description = "Retrieve profile, permissions, and institution scope of the currently authenticated principal.")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getCurrentUser(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("User is not authenticated"));
        }
        UserProfileResponse response = authService.getCurrentUser(userDetails);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/register")
    @Operation(summary = "Register User", description = "Register a new user account with role and optional college affiliation.")
    public ResponseEntity<ApiResponse<UserProfileResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        UserProfileResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "User registered successfully"));
    }

    @GetMapping("/registration-options")
    @Operation(summary = "Registration Metadata", description = "Fetch available roles, colleges, departments, and programs for registration.")
    public ResponseEntity<ApiResponse<in.college.erp.modules.auth.dto.response.RegistrationOptionsResponse>> getRegistrationOptions() {
        return ResponseEntity.ok(ApiResponse.ok(authService.getRegistrationOptions()));
    }

    @GetMapping("/login-history")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Recent Login & Auth Audit History", description = "Retrieve recent authentication attempts stored in PostgreSQL.")
    public ResponseEntity<ApiResponse<List<LoginHistory>>> getLoginHistory() {
        return ResponseEntity.ok(ApiResponse.ok(authService.getRecentLoginHistory()));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request Password Reset", description = "Issue a time-limited password reset token if the email exists.")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.message(
                "If an active account exists for that email, password reset instructions have been issued."
        ));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset Password", description = "Validate a password reset token and update the account password.")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.message("Password has been reset successfully. You may now sign in."));
    }

    private ResponseCookie buildRefreshTokenCookie(String token, long maxAgeSeconds, boolean isSecure) {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(isSecure)
                .path(AUTH_COOKIE_PATH)
                .maxAge(maxAgeSeconds)
                .sameSite("Lax")
                .build();
    }

    private ResponseCookie buildSessionIndicatorCookie(String value, long maxAgeSeconds, boolean isSecure) {
        return ResponseCookie.from(SESSION_INDICATOR_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(isSecure)
                .path("/")
                .maxAge(maxAgeSeconds)
                .sameSite("Lax")
                .build();
    }
}
