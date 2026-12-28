package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkCohortEnrollmentRequest {
    @NotNull(message = "Course ID is required")
    private Long courseId;

    private Long programId;
    private Long sectionId;
    private Long academicYearId;
    private Integer semesterNumber;
}
