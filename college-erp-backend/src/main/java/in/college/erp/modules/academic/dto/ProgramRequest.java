package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgramRequest {

    @NotNull(message = "Department ID is required")
    private Long departmentId;

    @NotBlank(message = "Program code is required")
    @Size(max = 50, message = "Program code cannot exceed 50 characters")
    private String code;

    @NotBlank(message = "Program name is required")
    @Size(max = 255, message = "Program name cannot exceed 255 characters")
    private String name;

    @NotBlank(message = "Degree type is required")
    private String degreeType;

    @Positive(message = "Duration years must be positive")
    @Builder.Default
    private int durationYears = 4;

    @Positive(message = "Total semesters must be positive")
    @Builder.Default
    private int totalSemesters = 8;
}
