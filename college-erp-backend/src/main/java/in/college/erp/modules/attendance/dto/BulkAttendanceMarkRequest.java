package in.college.erp.modules.attendance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkAttendanceMarkRequest {

    @NotEmpty(message = "Attendance records list must not be empty")
    @Valid
    private List<MarkAttendanceItem> records;
}
