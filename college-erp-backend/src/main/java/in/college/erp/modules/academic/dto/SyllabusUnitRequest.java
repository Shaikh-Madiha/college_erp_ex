package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.NotBlank;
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
public class SyllabusUnitRequest {

    @NotNull(message = "Course ID is required")
    private Long courseId;

    @NotNull(message = "Unit number is required")
    private Integer unitNumber;

    @NotBlank(message = "Unit title is required")
    private String title;

    private String description;

    private Integer hoursAllocated;
}
