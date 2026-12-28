package in.college.erp.modules.student.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Minimal, non-sensitive public projection returned when scanning a student QR ID card.
 * Intentionally excludes email, phone, address, guardian details, and private documents.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentQrVerificationDto {
    private boolean verified;
    private UUID publicId;
    private String fullName;
    private String initials;
    private String enrolmentNo;
    private String rollNumber;
    private String collegeName;
    private String collegeCode;
    private String departmentName;
    private String programName;
    private String programCode;
    private Integer currentSemester;
    private String sectionName;
    private String academicYear;
    private Integer admissionYear;
    private String status;
}
