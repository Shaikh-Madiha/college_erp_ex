package in.college.erp.modules.exam.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCourseExamRequest {
    @NotNull(message = "Exam Term ID is required")
    private Long examTermId;

    @NotNull(message = "Course ID is required")
    private Long courseId;

    @NotNull(message = "Max marks is required")
    @Positive(message = "Max marks must be greater than zero")
    private Integer maxMarks;

    @NotNull(message = "Passing marks is required")
    @Positive(message = "Passing marks must be greater than zero")
    private Integer passingMarks;

    private LocalDate examDate;

    @Builder.Default
    private Integer weightage = 100;

    @Builder.Default
    private Boolean isNonGraded = false;
}
