package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentExamAttemptDto {
    private Long id;
    private UUID publicId;
    private Long onlineExamId;
    private String examTitle;
    private Long studentId;
    private String studentName;
    private String enrolmentNo;
    private Instant startedAt;
    private Instant submittedAt;
    private BigDecimal score;
    private BigDecimal totalMarks;
    private BigDecimal passMarks;
    private String status;
    private Boolean isPassed;
}
