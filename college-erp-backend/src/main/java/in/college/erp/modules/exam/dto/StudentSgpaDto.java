package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentSgpaDto {
    private Long id;
    private UUID publicId;
    private Long studentId;
    private String studentName;
    private String enrolmentNo;
    private Long programId;
    private String programName;
    private Long academicYearId;
    private String academicYearName;
    private Integer semesterNumber;
    private Integer totalCredits;
    private Integer earnedCredits;
    private BigDecimal sgpa;
    private BigDecimal cgpa;
    private String status;
}
