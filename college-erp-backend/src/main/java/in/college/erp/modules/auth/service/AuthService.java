package in.college.erp.modules.auth.service;

import in.college.erp.modules.auth.dto.request.ForgotPasswordRequest;
import in.college.erp.modules.auth.dto.request.GoogleLoginRequest;
import in.college.erp.modules.auth.dto.request.LoginRequest;
import in.college.erp.modules.auth.dto.request.RefreshTokenRequest;
import in.college.erp.modules.auth.dto.request.RegisterRequest;
import in.college.erp.modules.auth.dto.request.ResetPasswordRequest;
import in.college.erp.modules.auth.dto.response.AuthResponse;
import in.college.erp.modules.auth.dto.response.RegistrationOptionsResponse;
import in.college.erp.modules.auth.dto.response.UserProfileResponse;
import in.college.erp.modules.auth.entity.LoginHistory;
import in.college.erp.modules.auth.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface AuthService {

    AuthResponse login(LoginRequest request, HttpServletRequest servletRequest);

    AuthResponse googleLogin(GoogleLoginRequest request, HttpServletRequest servletRequest);

    AuthResponse refreshToken(RefreshTokenRequest request);

    void logout(String authHeader, String refreshToken);

    UserProfileResponse getCurrentUser(CustomUserDetails userDetails);

    UserProfileResponse register(RegisterRequest request);

    RegistrationOptionsResponse getRegistrationOptions();

    List<LoginHistory> getRecentLoginHistory();

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);
}
