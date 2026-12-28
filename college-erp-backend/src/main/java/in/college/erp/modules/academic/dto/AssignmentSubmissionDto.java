package in.college.erp.modules.academic.dto;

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
public class AssignmentSubmissionDto {
    private Long id;
    private UUID publicId;
    private Long assignmentId;
    private String assignmentTitle;
    private Long studentId;
    private String studentName;
    private String enrolmentNo;
    private String rollNumber;
    private String submissionText;
    private String attachmentUrl;
    private Instant submittedAt;
    private BigDecimal marksObtained;
    private BigDecimal maxMarks;
    private String feedback;
    private String status;
}
