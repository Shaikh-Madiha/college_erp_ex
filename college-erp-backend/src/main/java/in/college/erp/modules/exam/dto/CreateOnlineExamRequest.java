package in.college.erp.modules.exam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOnlineExamRequest {

    @NotNull(message = "Course ID is required")
    private Long courseId;

    private Long sectionId;

    @NotNull(message = "Faculty ID is required")
    private Long facultyId;

    @NotBlank(message = "Exam title is required")
    private String title;

    private String description;

    @NotNull(message = "Duration in minutes is required")
    private Integer durationMinutes;

    @NotNull(message = "Start time is required")
    private Instant startTime;

    @NotNull(message = "End time is required")
    private Instant endTime;

    private BigDecimal totalMarks;

    private BigDecimal passMarks;

    private String status;

    @Builder.Default
    private List<QuestionItem> questions = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class QuestionItem {
        private String questionText;
        private String questionType;
        private BigDecimal marks;
        private Integer orderSeq;
        private List<OptionItem> options;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OptionItem {
        private String optionText;
        private Boolean isCorrect;
        private Integer orderSeq;
    }
}
