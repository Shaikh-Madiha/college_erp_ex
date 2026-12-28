package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentGradeSheetDto {
    private Long studentId;
    private String studentName;
    private String enrolmentNo;
    private String rollNumber;
    private String programName;
    private Integer semesterNumber;
    private String academicYear;
    private List<CourseGradeItemDto> courses;
    private Integer totalCredits;
    private Integer earnedCredits;
    private BigDecimal sgpa;
    private BigDecimal cgpa;
    private String overallResult; // PASS / FAIL / PROMOTED
}
