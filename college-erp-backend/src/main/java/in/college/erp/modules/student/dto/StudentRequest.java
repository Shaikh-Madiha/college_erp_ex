package in.college.erp.modules.student.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentRequest {

    private Long collegeId;

    private String enrolmentNo; // Optional: auto-generated if blank

    private String rollNumber;

    @NotBlank(message = "First name is mandatory")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Email is mandatory")
    @Email(message = "Must be a valid email address")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    @Size(max = 20, message = "Phone number must not exceed 20 characters")
    private String phoneNumber;

    private LocalDate dob;

    private String gender;

    private String bloodGroup;

    private LocalDate admissionDate;

    @NotNull(message = "Program is mandatory")
    private Long programId;

    private Long branchId;

    private Integer currentSemester;

    private Long sectionId;

    private Long academicYearId;

    private String category;

    private String status;

    private String guardianName;

    private String guardianPhone;

    private String guardianEmail;

    private String guardianRelation;

    private String emergencyContact;

    private String address;

    private String photoUrl;
}
