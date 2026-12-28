package in.college.erp.modules.attendance.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAttendanceSummaryDto {
    private Long studentId;
    private UUID studentPublicId;
    private String enrolmentNo;
    private String studentName;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private long totalSessions;
    private long attendedSessions;
    private double percentage;
    @JsonProperty("isShortage")
    private boolean isShortage; // true if percentage < 75.0%
}
