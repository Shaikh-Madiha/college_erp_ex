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
public class SectionRequest {

    @NotNull(message = "Semester ID is required")
    private Long semesterId;

    @NotBlank(message = "Section name is required")
    @Size(max = 50, message = "Section name cannot exceed 50 characters")
    private String name;

    @Positive(message = "Capacity must be positive")
    @Builder.Default
    private int capacity = 60;
}
