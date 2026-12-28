package in.college.erp.modules.academic.dto;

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
public class CourseDto {
    private Long id;
    private UUID publicId;
    private Long departmentId;
    private String departmentCode;
    private String departmentName;
    private Long programId;
    private String programCode;
    private String programName;
    private String code;
    private String name;
    private Integer credits;
    private String courseType;
    private Integer semesterNumber;
    private String syllabus;
    private Instant createdAt;
    private Instant updatedAt;
}
