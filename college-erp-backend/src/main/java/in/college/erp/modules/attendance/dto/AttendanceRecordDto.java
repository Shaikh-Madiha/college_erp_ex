package in.college.erp.modules.attendance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceRecordDto {
    private Long id;
    private UUID publicId;
    private Long sessionId;
    private Long studentId;
    private UUID studentPublicId;
    private String studentEnrolmentNo;
    private String studentRollNumber;
    private String studentName;
    private String status;
    private String remarks;
    private Long version;
    private Instant createdAt;
}
