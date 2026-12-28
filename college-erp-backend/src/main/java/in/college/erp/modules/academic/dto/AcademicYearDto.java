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
public class AcademicYearDto {

    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeCode;
    private String yearName;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean isCurrent;
    private Instant createdAt;
}
