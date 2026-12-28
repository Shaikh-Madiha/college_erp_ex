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
public class AllocationRequest {

    @NotNull(message = "Faculty ID is mandatory")
    private Long facultyId;

    @NotNull(message = "Course ID is mandatory")
    private Long courseId;

    private Long sectionId;

    private Long academicYearId;
}
