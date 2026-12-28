package in.college.erp.modules.faculty.dto;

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
public class FacultyDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeName;
    private Long userId;
    private String employeeId;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phoneNumber;
    private Long departmentId;
    private String departmentCode;
    private String departmentName;
    private String designation;
    private String qualification;
    private String specialization;
    private LocalDate joiningDate;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;
}
