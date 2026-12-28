package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamTermDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeName;
    private Long academicYearId;
    private String academicYearName;
    private String name;
    private String termType;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
}
