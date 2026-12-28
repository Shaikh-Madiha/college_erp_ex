package in.college.erp.modules.attendance.dto;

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
public class AttendanceShortageAlertDto {
    private Long studentId;
    private UUID studentPublicId;
    private String enrolmentNo;
    private String studentName;
    private String studentEmail;
    private String studentPhone;
    private String guardianPhone;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private long totalSessions;
    private long attendedSessions;
    private double attendancePercentage;
    private String alertLevel; // CRITICAL (<65%), WARNING (65%-75%)
}
