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
public class AllocationDto {
    private Long id;
    private UUID publicId;
    private Long facultyId;
    private String facultyEmployeeId;
    private String facultyName;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private Long sectionId;
    private String sectionName;
    private Long academicYearId;
    private String academicYearName;
    private Instant createdAt;
}
