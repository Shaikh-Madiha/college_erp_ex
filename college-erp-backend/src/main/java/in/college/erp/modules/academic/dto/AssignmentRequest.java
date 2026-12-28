package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentRequest {

    @NotNull(message = "Course ID is required")
    private Long courseId;

    private Long sectionId;

    @NotNull(message = "Faculty ID is required")
    private Long facultyId;

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    private String attachmentUrl;

    @NotNull(message = "Due date is required")
    private Instant dueDate;

    @NotNull(message = "Max marks is required")
    private BigDecimal maxMarks;

    private String status; // DRAFT or PUBLISHED
}
