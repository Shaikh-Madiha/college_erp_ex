package in.college.erp.modules.exam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateExamTermRequest {
    @NotNull(message = "College ID is required")
    private Long collegeId;

    @NotNull(message = "Academic Year ID is required")
    private Long academicYearId;

    @NotBlank(message = "Exam term name is required")
    private String name;

    @Builder.Default
    private String termType = "END_TERM"; // INTERNAL, MID_TERM, END_TERM, PRACTICAL

    private LocalDate startDate;
    private LocalDate endDate;
}
