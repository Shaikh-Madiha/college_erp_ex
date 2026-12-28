package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnlineExamDto {
    private Long id;
    private UUID publicId;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private Long sectionId;
    private String sectionName;
    private Long facultyId;
    private String facultyName;
    private String title;
    private String description;
    private Integer durationMinutes;
    private Instant startTime;
    private Instant endTime;
    private BigDecimal totalMarks;
    private BigDecimal passMarks;
    private String status;
    private Integer questionCount;
    @Builder.Default
    private List<OnlineExamQuestionDto> questions = new ArrayList<>();
}
