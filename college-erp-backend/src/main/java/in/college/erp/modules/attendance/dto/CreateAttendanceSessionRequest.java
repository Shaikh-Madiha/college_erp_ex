package in.college.erp.modules.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAttendanceSessionRequest {

    private Long collegeId;

    @NotNull(message = "Course ID is mandatory")
    private Long courseId;

    @NotNull(message = "Section ID is mandatory")
    private Long sectionId;

    @NotNull(message = "Faculty ID is mandatory")
    private Long facultyId;

    private Long roomId;

    @NotNull(message = "Session date is mandatory")
    private LocalDate sessionDate;

    @NotNull(message = "Period number is mandatory")
    private Integer periodNumber;

    private String topic;
}
