package in.college.erp.modules.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Valid email is required")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "First name is required")
    private String firstName;

    private String lastName;

    private String phoneNumber;

    private String roleName;

    // College & Institution
    private Long collegeId;
    private String collegeName;
    private String collegeCode;

    // Department & Program
    private Long departmentId;
    private String departmentName;
    private String departmentCode;
    private Long programId;
    private String programName;

    // Faculty specific
    private String employeeId;
    private String designation;

    // Student specific
    private String enrolmentNo;
    private String rollNumber;
    private Integer currentSemester;
}
