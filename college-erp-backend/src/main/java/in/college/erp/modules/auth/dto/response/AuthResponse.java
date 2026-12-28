package in.college.erp.modules.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String accessToken;

    @JsonIgnore
    private String refreshToken;

    @Builder.Default
    private String tokenType = "Bearer";

    private long expiresInMs;

    private UUID userPublicId;

    private String username;

    private String email;

    private String firstName;

    private String lastName;

    private Long collegeId;

    private String collegeCode;

    private String collegeName;

    private Long departmentId;

    private String departmentCode;

    private String departmentName;

    private Long facultyId;

    private Long studentId;

    private UUID studentPublicId;

    private Set<String> roles;

    private Set<String> permissions;
}
