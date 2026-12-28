package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseGradeItemDto {
    private String courseCode;
    private String courseName;
    private Integer credits;
    private Integer maxMarks;
    private BigDecimal marksObtained;
    private Integer gradePoint;
    private String gradeLetter;
    private Integer creditPoints; // credits * gradePoint
    private Boolean isNonGraded;
    private String resultStatus;
    private String result; // PASS / FAIL
}
