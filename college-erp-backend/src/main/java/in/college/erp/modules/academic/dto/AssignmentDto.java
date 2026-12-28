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
public class AssignmentDto {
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
    private String attachmentUrl;
    private Instant dueDate;
    private BigDecimal maxMarks;
    private String status;
    private Instant createdAt;
    private Long submissionCount;
    private Long gradedCount;
}
