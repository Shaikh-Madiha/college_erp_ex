package in.college.erp.modules.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentAttendanceHistoryDto {
    private Long id;
    private UUID sessionPublicId;
    private LocalDate sessionDate;
    private Integer periodNumber;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private String sectionName;
    private String facultyName;
    private String topic;
    private String status;
    private String remarks;
    private Instant markedAt;
}
