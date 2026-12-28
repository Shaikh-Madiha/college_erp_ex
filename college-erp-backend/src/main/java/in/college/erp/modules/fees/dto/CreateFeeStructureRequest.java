package in.college.erp.modules.fees.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateFeeStructureRequest {
    private Long collegeId;

    @NotNull(message = "Program ID is required")
    private Long programId;

    @NotNull(message = "Academic Year ID is required")
    private Long academicYearId;

    @NotNull(message = "Semester number is required")
    private Integer semesterNumber;

    @NotBlank(message = "Fee Structure name is required")
    private String name;

    private LocalDate dueDate;

    @NotEmpty(message = "At least one fee item must be specified")
    @Valid
    private List<FeeItemRequest> items;
}
