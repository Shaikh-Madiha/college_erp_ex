package in.college.erp.modules.exam.dto;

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
public class CourseExamDto {
    private Long id;
    private UUID publicId;
    private Long examTermId;
    private String examTermName;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private Integer credits;
    private Integer semesterNumber;
    private Integer maxMarks;
    private Integer passingMarks;
    private LocalDate examDate;
    private Integer weightage;
    private String resultStatus;
    private Boolean isLocked;
    private Boolean isNonGraded;
    private Instant submittedAt;
    private Instant moderatedAt;
    private Instant approvedAt;
    private Instant publishedAt;
}
