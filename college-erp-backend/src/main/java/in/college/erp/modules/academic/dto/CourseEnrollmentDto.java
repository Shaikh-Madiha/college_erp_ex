package in.college.erp.modules.academic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseEnrollmentDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private Long studentId;
    private String studentName;
    private String enrolmentNo;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private Integer credits;
    private Long academicYearId;
    private String academicYearName;
    private Integer semesterNumber;
    private String status;
    private Instant enrolledAt;
}
