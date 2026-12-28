package in.college.erp.modules.academic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SemesterDto {

    private Long id;
    private UUID publicId;
    private Long programId;
    private String programCode;
    private String programName;
    private Long academicYearId;
    private String academicYearName;
    private int semesterNumber;
    private String termType;
    private LocalDate startDate;
    private LocalDate endDate;
    private Instant createdAt;
}
