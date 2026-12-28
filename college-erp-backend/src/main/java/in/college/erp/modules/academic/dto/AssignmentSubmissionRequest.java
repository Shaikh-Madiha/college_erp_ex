package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentSubmissionRequest {

    @NotNull(message = "Student ID is required")
    private Long studentId;

    private String submissionText;

    private String attachmentUrl;
}
