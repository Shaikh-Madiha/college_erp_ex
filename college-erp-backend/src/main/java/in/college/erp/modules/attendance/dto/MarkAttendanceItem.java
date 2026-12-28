package in.college.erp.modules.attendance.dto;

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
public class MarkAttendanceItem {

    @NotNull(message = "Student ID is mandatory")
    private Long studentId;

    @NotBlank(message = "Status is mandatory (PRESENT, ABSENT, LATE, ON_DUTY)")
    private String status;

    private String remarks;

    private Long version;
}
