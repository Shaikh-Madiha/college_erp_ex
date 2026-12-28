package in.college.erp.modules.student.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeName;
    private Long departmentId;
    private String departmentCode;
    private String departmentName;
    private Long userId;
    private String enrolmentNo;
    private String rollNumber;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phoneNumber;
    private LocalDate dob;
    private String gender;
    private String bloodGroup;
    private LocalDate admissionDate;
    private Long programId;
    private String programCode;
    private String programName;
    private Long branchId;
    private String branchName;
    private Integer currentSemester;
    private Long sectionId;
    private String sectionName;
    private Long academicYearId;
    private String academicYearName;
    private String category;
    private String status;
    private String guardianName;
    private String guardianPhone;
    private String guardianEmail;
    private String guardianRelation;
    private String emergencyContact;
    private String address;
    private String photoUrl;
    private Instant createdAt;
    private Instant updatedAt;
}
