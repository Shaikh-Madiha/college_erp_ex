package in.college.erp.modules.auth.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.exception.TokenRefreshException;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.AdminDepartment;
import in.college.erp.modules.academic.entity.Branch;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.entity.Semester;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.AdminDepartmentRepository;
import in.college.erp.modules.academic.repository.BranchRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.academic.repository.SemesterRepository;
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
import in.college.erp.modules.auth.entity.PasswordResetToken;
import in.college.erp.modules.auth.entity.RefreshToken;
import in.college.erp.modules.auth.entity.Role;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.auth.repository.LoginHistoryRepository;
import in.college.erp.modules.auth.repository.PasswordResetTokenRepository;
import in.college.erp.modules.auth.repository.RefreshTokenRepository;
import in.college.erp.modules.auth.repository.RoleRepository;
import in.college.erp.modules.auth.repository.UserRepository;
import in.college.erp.modules.auth.security.CustomUserDetails;
import in.college.erp.modules.auth.security.JwtService;
import in.college.erp.modules.auth.security.TokenBlacklistService;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.entity.University;
import in.college.erp.modules.institution.entity.UserCollege;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.repository.UniversityRepository;
import in.college.erp.modules.institution.repository.UserCollegeRepository;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_TIME_DURATION_MINUTES = 15;
    private static final long REFRESH_TOKEN_DURATION_DAYS = 7;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final UniversityRepository universityRepository;
    private final CollegeRepository collegeRepository;
    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final AdminDepartmentRepository adminDepartmentRepository;
    private final UserCollegeRepository userCollegeRepository;
    private final AcademicYearRepository academicYearRepository;
    private final BranchRepository branchRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final PasswordResetEmailService passwordResetEmailService;

    @Value("${google.client-id:}")
    private String googleClientId;

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest servletRequest) {
        String identifier = request.getUsernameOrEmail().trim();
        String ipAddress = extractClientIp(servletRequest);
        String userAgent = servletRequest != null ? servletRequest.getHeader("User-Agent") : "Unknown";

        Optional<User> userOpt = userRepository.findByUsernameOrEmailWithRolesAndPermissions(identifier);

        if (userOpt.isEmpty()) {
            recordLoginAttempt(null, identifier, ipAddress, userAgent, "FAILED_USER_NOT_FOUND");
            throw new BadCredentialsException("Invalid username or password");
        }

        User user = userOpt.get();

        // Check account status
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            recordLoginAttempt(user, identifier, ipAddress, userAgent, "FAILED_INACTIVE_ACCOUNT");
            throw new BadCredentialsException("Account is not active. Status: " + user.getStatus());
        }

        // Check account lockout
        if (user.getLockedUntil() != null) {
            if (Instant.now().isBefore(user.getLockedUntil())) {
                long minutesLeft = ChronoUnit.MINUTES.between(Instant.now(), user.getLockedUntil()) + 1;
                recordLoginAttempt(user, identifier, ipAddress, userAgent, "FAILED_LOCKED");
                throw new BadCredentialsException("Account is temporarily locked. Please try again in " + minutesLeft + " minutes.");
            } else {
                // Lockout period expired, unlock account
                user.setLockedUntil(null);
                user.setFailedLoginAttempts(0);
            }
        }

        // Validate password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int failedAttempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(failedAttempts);

            if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(Instant.now().plus(LOCK_TIME_DURATION_MINUTES, ChronoUnit.MINUTES));
                log.warn("Account [{}] locked for {} minutes due to {} failed login attempts",
                        user.getUsername(), LOCK_TIME_DURATION_MINUTES, failedAttempts);
            }
            userRepository.save(user);
            recordLoginAttempt(user, identifier, ipAddress, userAgent, "FAILED_BAD_CREDENTIALS");
            throw new BadCredentialsException("Invalid username or password");
        }

        // Password verified successfully: reset failed attempts
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        // Record successful login
        recordLoginAttempt(user, identifier, ipAddress, userAgent, "SUCCESS");

        // Generate tokens
        CustomUserDetails userDetails = CustomUserDetails.build(user);
        String accessToken = jwtService.generateAccessToken(userDetails);
        String refreshTokenStr = UUID.randomUUID().toString();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(sha256Hex(refreshTokenStr))
                .expiresAt(Instant.now().plus(REFRESH_TOKEN_DURATION_DAYS, ChronoUnit.DAYS))
                .isRevoked(false)
                .ipAddress(ipAddress)
                .deviceInfo(userAgent)
                .build();
        refreshTokenRepository.save(refreshToken);

        return buildAuthResponse(user, accessToken, refreshTokenStr);
    }

    @Override
    @Transactional
    @SuppressWarnings("unchecked")
    public AuthResponse googleLogin(GoogleLoginRequest request, HttpServletRequest servletRequest) {
        String ipAddress = extractClientIp(servletRequest);
        String userAgent = servletRequest != null ? servletRequest.getHeader("User-Agent") : "Unknown";

        if (!StringUtils.hasText(googleClientId)) {
            throw new IllegalStateException("Google sign-in is not configured on the server.");
        }

        Map<String, Object> tokenInfo;
        try {
            RestTemplate restTemplate = new RestTemplate();
            tokenInfo = restTemplate.getForObject(
                    "https://oauth2.googleapis.com/tokeninfo?id_token={idToken}",
                    Map.class,
                    request.getIdToken().trim()
            );
        } catch (RestClientException ex) {
            recordLoginAttempt(null, "google_oauth", ipAddress, userAgent, "FAILED_GOOGLE_INVALID_TOKEN");
            throw new BadCredentialsException("Google sign-in token is invalid or expired.");
        }

        if (tokenInfo == null) {
            throw new BadCredentialsException("Unable to verify Google sign-in token.");
        }

        String audience = String.valueOf(tokenInfo.getOrDefault("aud", ""));
        String email = String.valueOf(tokenInfo.getOrDefault("email", "")).trim().toLowerCase();
        boolean emailVerified = "true".equalsIgnoreCase(String.valueOf(tokenInfo.getOrDefault("email_verified", "false")));

        if (!googleClientId.trim().equals(audience)) {
            recordLoginAttempt(null, email.isEmpty() ? "google_oauth" : email, ipAddress, userAgent, "FAILED_GOOGLE_AUD_MISMATCH");
            throw new BadCredentialsException("Google sign-in token does not match this application.");
        }

        if (!StringUtils.hasText(email) || !emailVerified) {
            recordLoginAttempt(null, email.isEmpty() ? "google_oauth" : email, ipAddress, userAgent, "FAILED_GOOGLE_UNVERIFIED_EMAIL");
            throw new BadCredentialsException("Your Google account email must be verified to sign in.");
        }

        Optional<User> userOpt = userRepository.findByUsernameOrEmailWithRolesAndPermissions(email);
        if (userOpt.isEmpty()) {
            recordLoginAttempt(null, email, ipAddress, userAgent, "FAILED_GOOGLE_USER_NOT_FOUND");
            throw new BadCredentialsException("No College ERP account is linked to " + email + ". Students can register first; staff should contact an administrator.");
        }

        User user = userOpt.get();
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            recordLoginAttempt(user, email, ipAddress, userAgent, "FAILED_INACTIVE_ACCOUNT");
            throw new BadCredentialsException("Account is not active. Status: " + user.getStatus());
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        recordLoginAttempt(user, email, ipAddress, userAgent, "SUCCESS_GOOGLE");

        CustomUserDetails userDetails = CustomUserDetails.build(user);
        String accessToken = jwtService.generateAccessToken(userDetails);
        String refreshTokenStr = UUID.randomUUID().toString();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(sha256Hex(refreshTokenStr))
                .expiresAt(Instant.now().plus(REFRESH_TOKEN_DURATION_DAYS, ChronoUnit.DAYS))
                .isRevoked(false)
                .ipAddress(ipAddress)
                .deviceInfo(userAgent)
                .build();
        refreshTokenRepository.save(refreshToken);

        return buildAuthResponse(user, accessToken, refreshTokenStr);
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String tokenStr = request.getRefreshToken().trim();

        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(sha256Hex(tokenStr))
                .orElseThrow(() -> new TokenRefreshException("Refresh token was not found in database"));

        if (refreshToken.isRevoked()) {
            throw new TokenRefreshException("Refresh token has been revoked");
        }

        if (refreshToken.getExpiresAt().isBefore(Instant.now())) {
            refreshToken.setRevoked(true);
            refreshTokenRepository.save(refreshToken);
            throw new TokenRefreshException("Refresh token has expired. Please sign in again.");
        }

        User user = refreshToken.getUser();
        if (user.isDeleted() || !"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new TokenRefreshException("User account is inactive or disabled");
        }

        // Rotate refresh token: revoke current token and generate a new one
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);

        String newRefreshTokenStr = UUID.randomUUID().toString();
        RefreshToken newRefreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(sha256Hex(newRefreshTokenStr))
                .expiresAt(Instant.now().plus(REFRESH_TOKEN_DURATION_DAYS, ChronoUnit.DAYS))
                .isRevoked(false)
                .deviceInfo(refreshToken.getDeviceInfo())
                .ipAddress(refreshToken.getIpAddress())
                .build();
        refreshTokenRepository.save(newRefreshToken);

        CustomUserDetails userDetails = CustomUserDetails.build(user);
        String newAccessToken = jwtService.generateAccessToken(userDetails);

        return buildAuthResponse(user, newAccessToken, newRefreshTokenStr);
    }

    @Override
    @Transactional
    public void logout(String authHeader, String refreshTokenStr) {
        if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            String jwt = authHeader.substring(7);
            try {
                String jti = jwtService.extractJti(jwt);
                Date expiration = jwtService.extractExpiration(jwt);
                long remainingTtl = expiration.getTime() - System.currentTimeMillis();
                if (remainingTtl > 0 && jti != null) {
                    tokenBlacklistService.blacklistToken(jti, remainingTtl);
                }
            } catch (Exception e) {
                log.warn("Could not extract details for token blacklisting: {}", e.getMessage());
            }
        }

        if (StringUtils.hasText(refreshTokenStr)) {
            refreshTokenRepository.findByTokenHash(sha256Hex(refreshTokenStr.trim()))
                    .ifPresent(token -> {
                        token.setRevoked(true);
                        refreshTokenRepository.save(token);
                    });
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser(CustomUserDetails userDetails) {
        User user = userRepository.findByIdWithRolesAndPermissions(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userDetails.getId()));

        return mapToUserProfileResponse(user);
    }

    @Override
    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        String normalizedUsername = request.getUsername().trim();
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new IllegalArgumentException("Username '" + normalizedUsername + "' is already taken");
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email '" + normalizedEmail + "' is already registered");
        }

        // Public self-registration must never grant privileged roles. Staff accounts
        // should be provisioned through an authenticated administrative workflow.
        String rawRoleName = "ROLE_STUDENT";
        final String roleName = rawRoleName.startsWith("ROLE_") ? rawRoleName : "ROLE_" + rawRoleName;

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", roleName));

        College college = null;
        if (!"ROLE_SUPER_ADMIN".equals(roleName)) {
            if (request.getCollegeId() != null) {
                college = collegeRepository.findByIdAndIsDeletedFalse(request.getCollegeId()).orElse(null);
            }
            if (college == null && StringUtils.hasText(request.getCollegeCode())) {
                college = collegeRepository.findByCode(request.getCollegeCode().trim().toUpperCase()).orElse(null);
            }
            if (college == null && StringUtils.hasText(request.getCollegeName())) {
                List<College> all = collegeRepository.findAllByIsDeletedFalse();
                for (College c : all) {
                    if (c.getName().equalsIgnoreCase(request.getCollegeName().trim())) {
                        college = c;
                        break;
                    }
                }
            }
            if (college == null || college.isDeleted()) {
                throw new IllegalArgumentException("Select a valid active institution before registering");
            }
        }

        Set<Role> roles = new HashSet<>();
        roles.add(role);

        String tenantId = college != null && StringUtils.hasText(college.getTenantId()) ? college.getTenantId() : "default";

        User user = User.builder()
                .username(normalizedUsername)
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName() != null ? request.getLastName().trim() : "")
                .phoneNumber(StringUtils.hasText(request.getPhoneNumber()) ? request.getPhoneNumber().trim() : null)
                .status("ACTIVE")
                .college(college)
                .roles(roles)
                .build();
        user.setTenantId(tenantId);

        User savedUser = userRepository.save(user);

        if (college != null) {
            userCollegeRepository.save(UserCollege.builder()
                    .user(savedUser)
                    .college(college)
                    .isPrimary(true)
                    .build());
        }

        // Resolve Department for Academic Admin / Faculty / Student
        Department dept = null;
        if (request.getDepartmentId() != null) {
            dept = departmentRepository.findByIdAndIsDeletedFalse(request.getDepartmentId()).orElse(null);
        }
        if (dept == null || college == null || !dept.getCollege().getId().equals(college.getId())) {
            throw new IllegalArgumentException("Select a valid department in the chosen institution");
        }
        savedUser.setDepartment(dept);
        userRepository.save(savedUser);

        // Handle Role Specific Entities
        if ("ROLE_FACULTY".equals(roleName)) {
            if (college == null || dept == null) {
                throw new IllegalArgumentException("A valid college and department are required to register as Faculty.");
            }
            String empId = StringUtils.hasText(request.getEmployeeId())
                    ? request.getEmployeeId().trim()
                    : "FAC-" + college.getCode() + "-" + String.format("%03d", savedUser.getId());
            if (facultyRepository.existsByEmployeeId(empId)) {
                throw new IllegalArgumentException("Employee ID '" + empId + "' is already registered");
            }
            String designation = StringUtils.hasText(request.getDesignation())
                    ? request.getDesignation().trim()
                    : "Assistant Professor";

            Faculty faculty = Faculty.builder()
                    .user(savedUser)
                    .college(college)
                    .department(dept)
                    .employeeId(empId)
                    .firstName(savedUser.getFirstName())
                    .lastName(savedUser.getLastName())
                    .email(savedUser.getEmail())
                    .phoneNumber(savedUser.getPhoneNumber())
                    .designation(designation)
                    .joiningDate(LocalDate.now())
                    .status("ACTIVE")
                    .build();
            faculty.setTenantId(tenantId);
            facultyRepository.save(faculty);
        } else if ("ROLE_STUDENT".equals(roleName)) {
            if (college == null) {
                throw new IllegalArgumentException("A valid college is required to register as Student.");
            }
            Program prog = null;
            if (request.getProgramId() != null) {
                prog = programRepository.findByIdAndIsDeletedFalse(request.getProgramId()).orElse(null);
            }
            if (prog == null || !prog.getDepartment().getId().equals(dept.getId())) {
                throw new IllegalArgumentException("A valid degree program is required to register as Student.");
            }

            String enrNo = StringUtils.hasText(request.getEnrolmentNo())
                    ? request.getEnrolmentNo().trim()
                    : "ENR-2026-" + college.getCode() + "-" + String.format("%04d", savedUser.getId());
            if (studentRepository.existsByEnrolmentNo(enrNo)) {
                throw new IllegalArgumentException("Enrolment number '" + enrNo + "' is already registered");
            }
            String rollNo = StringUtils.hasText(request.getRollNumber())
                    ? request.getRollNumber().trim()
                    : "26CS" + String.format("%03d", savedUser.getId());
            int sem = request.getCurrentSemester() != null ? request.getCurrentSemester() : 1;

            AcademicYear academicYear = academicYearRepository.findByIsCurrentTrueAndIsDeletedFalse().orElse(null);
            Branch branch = branchRepository.findByProgramIdAndIsDeletedFalse(prog.getId()).stream().findFirst().orElse(null);
            Section section = null;
            if (academicYear != null) {
                Optional<Semester> semOpt = semesterRepository.findByProgramIdAndAcademicYearIdAndSemesterNumber(
                        prog.getId(), academicYear.getId(), sem);
                if (semOpt.isPresent()) {
                    section = sectionRepository.findBySemesterIdAndIsDeletedFalse(semOpt.get().getId())
                            .stream().findFirst().orElse(null);
                }
            }

            Student student = Student.builder()
                    .user(savedUser)
                    .college(college)
                    .department(dept)
                    .program(prog)
                    .branch(branch)
                    .section(section)
                    .academicYear(academicYear)
                    .enrolmentNo(enrNo)
                    .rollNumber(rollNo)
                    .firstName(savedUser.getFirstName())
                    .lastName(savedUser.getLastName())
                    .email(savedUser.getEmail())
                    .phoneNumber(savedUser.getPhoneNumber())
                    .currentSemester(sem)
                    .admissionDate(LocalDate.now())
                    .status("ACTIVE")
                    .build();
            student.setTenantId(tenantId);
            studentRepository.save(student);
            passwordResetEmailService.sendWelcomeEmail(savedUser, enrNo);
        } else if ("ROLE_ADMIN".equals(roleName) && dept != null) {
            AdminDepartment adminDept = AdminDepartment.builder()
                    .user(savedUser)
                    .department(dept)
                    .tenantId(tenantId)
                    .build();
            adminDepartmentRepository.save(adminDept);
        }

        return mapToUserProfileResponse(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public RegistrationOptionsResponse getRegistrationOptions() {
        List<RegistrationOptionsResponse.RoleOption> roles = List.of(
                new RegistrationOptionsResponse.RoleOption("ROLE_STUDENT", "Student", "Learner / Cohort Access")
        );

        List<RegistrationOptionsResponse.UniversityOption> universities = universityRepository
                .findAllByIsActiveTrueOrderByUniversityNameAsc()
                .stream()
                .map(u -> new RegistrationOptionsResponse.UniversityOption(
                        u.getId(),
                        u.getUniversityCode(),
                        u.getUniversityName(),
                        u.getUniversityType() != null ? u.getUniversityType().name() : null,
                        u.getDistrict(),
                        u.getState()
                ))
                .collect(Collectors.toList());

        List<RegistrationOptionsResponse.CollegeOption> colleges = collegeRepository.findAllByIsDeletedFalse()
                .stream()
                .map(c -> new RegistrationOptionsResponse.CollegeOption(
                        c.getId(),
                        c.getUniversity() != null ? c.getUniversity().getId() : null,
                        c.getCode(),
                        c.getName(),
                        c.getDistrict(),
                        c.getCity(),
                        c.getInstitutionType()
                ))
                .collect(Collectors.toList());

        List<RegistrationOptionsResponse.DepartmentOption> departments = new ArrayList<>();
        List<RegistrationOptionsResponse.ProgramOption> programs = new ArrayList<>();

        for (RegistrationOptionsResponse.CollegeOption col : colleges) {
            List<Department> depts = departmentRepository.findByCollegeIdAndIsDeletedFalse(col.getId());
            for (Department d : depts) {
                departments.add(new RegistrationOptionsResponse.DepartmentOption(d.getId(), col.getId(), d.getCode(), d.getName()));
                List<Program> progs = programRepository.findByDepartmentIdAndIsDeletedFalse(d.getId());
                for (Program p : progs) {
                    programs.add(new RegistrationOptionsResponse.ProgramOption(
                            p.getId(),
                            d.getId(),
                            p.getCode(),
                            p.getName(),
                            p.getDegreeType(),
                            p.getDurationYears(),
                            p.getTotalSemesters()
                    ));
                }
            }
        }

        return RegistrationOptionsResponse.builder()
                .roles(roles)
                .universities(universities)
                .colleges(colleges)
                .departments(departments)
                .programs(programs)
                .build();
    }

    private void recordLoginAttempt(User user, String usernameAttempted, String ipAddress, String userAgent, String status) {
        try {
            LoginHistory history = LoginHistory.builder()
                    .user(user)
                    .usernameAttempted(usernameAttempted)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent != null && userAgent.length() > 500 ? userAgent.substring(0, 500) : userAgent)
                    .status(status)
                    .attemptedAt(Instant.now())
                    .build();
            loginHistoryRepository.save(history);
        } catch (Exception e) {
            log.warn("Failed to persist login history record: {}", e.getMessage());
        }
    }

    private String extractClientIp(HttpServletRequest request) {
        if (request == null) return "Unknown";
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xfHeader)) {
            return xfHeader.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        Set<String> permissionNames = user.getRoles().stream()
                .filter(r -> r.getPermissions() != null)
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getName())
                .collect(Collectors.toSet());

        Long collegeId = user.getCollege() != null ? user.getCollege().getId() : null;
        String collegeCode = user.getCollege() != null ? user.getCollege().getCode() : null;
        String collegeName = user.getCollege() != null ? user.getCollege().getName() : null;

        Student student = studentRepository.findByUserId(user.getId()).orElse(null);
        Long studentId = student != null ? student.getId() : null;
        UUID studentPublicId = student != null ? student.getPublicId() : null;

        Long facultyId = facultyRepository.findByUserId(user.getId())
                .map(Faculty::getId)
                .orElse(null);

        Department resolvedDept = user.getDepartment();
        if (resolvedDept == null && student != null) {
            resolvedDept = student.getDepartment();
        }
        if (resolvedDept == null) {
            Faculty fac = facultyRepository.findByUserId(user.getId()).orElse(null);
            if (fac != null) resolvedDept = fac.getDepartment();
        }
        if (resolvedDept == null) {
            List<AdminDepartment> adList = adminDepartmentRepository.findByUserId(user.getId());
            if (!adList.isEmpty()) resolvedDept = adList.get(0).getDepartment();
        }

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getAccessTokenExpirationMs())
                .userPublicId(user.getPublicId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .collegeId(collegeId)
                .collegeCode(collegeCode)
                .collegeName(collegeName)
                .departmentId(resolvedDept != null ? resolvedDept.getId() : null)
                .departmentCode(resolvedDept != null ? resolvedDept.getCode() : null)
                .departmentName(resolvedDept != null ? resolvedDept.getName() : null)
                .studentId(studentId)
                .studentPublicId(studentPublicId)
                .facultyId(facultyId)
                .roles(roleNames)
                .permissions(permissionNames)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoginHistory> getRecentLoginHistory() {
        return loginHistoryRepository.findTop50ByOrderByAttemptedAtDesc();
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isEmpty()) {
            return;
        }
        User user = userOpt.get();
        if (user.isDeleted() || !"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            return;
        }

        passwordResetTokenRepository.invalidateActiveTokensForUser(user.getId(), Instant.now());

        byte[] randomBytes = new byte[32];
        new SecureRandom().nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        String tokenHash = sha256Hex(rawToken);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(30, ChronoUnit.MINUTES))
                .build();
        passwordResetTokenRepository.save(resetToken);

        passwordResetEmailService.sendPasswordResetEmail(user, rawToken);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String rawToken = request.getToken().trim();
        String tokenHash = sha256Hex(rawToken);
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired password reset token"));

        if (resetToken.getUsedAt() != null || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Password reset token has expired or already been used");
        }

        User user = resetToken.getUser();
        if (user.isDeleted() || !"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new IllegalArgumentException("Account is not active");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        resetToken.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(resetToken);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        Set<String> permissionNames = user.getRoles().stream()
                .filter(r -> r.getPermissions() != null)
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getName())
                .collect(Collectors.toSet());

        Student student = studentRepository.findByUserId(user.getId()).orElse(null);
        Faculty faculty = facultyRepository.findByUserId(user.getId()).orElse(null);

        Department resolvedDept = user.getDepartment();
        if (resolvedDept == null && student != null) {
            resolvedDept = student.getDepartment();
        }
        if (resolvedDept == null && faculty != null) {
            resolvedDept = faculty.getDepartment();
        }
        if (resolvedDept == null) {
            List<AdminDepartment> adList = adminDepartmentRepository.findByUserId(user.getId());
            if (!adList.isEmpty()) resolvedDept = adList.get(0).getDepartment();
        }

        return UserProfileResponse.builder()
                .id(user.getId())
                .publicId(user.getPublicId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus())
                .collegeId(user.getCollege() != null ? user.getCollege().getId() : null)
                .collegeCode(user.getCollege() != null ? user.getCollege().getCode() : null)
                .collegeName(user.getCollege() != null ? user.getCollege().getName() : null)
                .departmentId(resolvedDept != null ? resolvedDept.getId() : null)
                .departmentCode(resolvedDept != null ? resolvedDept.getCode() : null)
                .departmentName(resolvedDept != null ? resolvedDept.getName() : null)
                .studentId(student != null ? student.getId() : null)
                .studentPublicId(student != null ? student.getPublicId() : null)
                .facultyId(faculty != null ? faculty.getId() : null)
                .enrolmentNo(student != null ? student.getEnrolmentNo() : null)
                .rollNumber(student != null ? student.getRollNumber() : null)
                .programName(student != null && student.getProgram() != null ? student.getProgram().getName() : null)
                .currentSemester(student != null ? student.getCurrentSemester() : null)
                .sectionName(student != null && student.getSection() != null ? student.getSection().getName() : null)
                .employeeId(faculty != null ? faculty.getEmployeeId() : null)
                .designation(faculty != null ? faculty.getDesignation() : null)
                .roles(roleNames)
                .permissions(permissionNames)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
