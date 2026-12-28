package in.college.erp.modules.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceSessionDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private Long sectionId;
    private String sectionName;
    private Long facultyId;
    private String facultyName;
    private Long roomId;
    private String roomNumber;
    private LocalDate sessionDate;
    private Integer periodNumber;
    private String status;
    private String topic;
    private Integer totalStudents;
    private Integer presentStudents;
    private Integer absentStudents;
    private Double attendancePercentage;
    private List<AttendanceRecordDto> records;
    private Instant createdAt;
}
