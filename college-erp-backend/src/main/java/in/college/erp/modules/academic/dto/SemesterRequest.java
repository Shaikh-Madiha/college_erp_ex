package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SemesterRequest {

    @NotNull(message = "Program ID is required")
    private Long programId;

    @NotNull(message = "Academic Year ID is required")
    private Long academicYearId;

    @Positive(message = "Semester number must be positive")
    private int semesterNumber;

    @NotBlank(message = "Term type is required (e.g. ODD, EVEN, SUMMER)")
    private String termType;

    private LocalDate startDate;

    private LocalDate endDate;
}
