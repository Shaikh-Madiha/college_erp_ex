package in.college.erp.modules.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {

    private Long id;

    private UUID publicId;

    private String username;

    private String email;

    private String firstName;

    private String lastName;

    private String phoneNumber;

    private String status;

    private Long collegeId;

    private String collegeCode;

    private String collegeName;

    private Long departmentId;

    private String departmentCode;

    private String departmentName;

    private Long studentId;

    private UUID studentPublicId;

    private Long facultyId;

    private String enrolmentNo;

    private String rollNumber;

    private String programName;

    private Integer currentSemester;

    private String sectionName;

    private String employeeId;

    private String designation;

    private Set<String> roles;

    private Set<String> permissions;

    private Instant createdAt;

    private Instant updatedAt;
}
