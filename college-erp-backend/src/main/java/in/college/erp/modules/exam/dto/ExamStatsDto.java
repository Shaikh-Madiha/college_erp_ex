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
public class ExamStatsDto {
    private long totalExamTerms;
    private long totalCourseExams;
    private long totalMarksRecorded;
    private long totalSgpaEvaluated;
    private BigDecimal averageSgpa;
    private double overallPassPercentage;
}
