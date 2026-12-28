package in.college.erp.modules.fees.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeStructureDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeName;
    private Long programId;
    private String programCode;
    private String programName;
    private Long academicYearId;
    private String academicYearName;
    private Integer semesterNumber;
    private String name;
    private BigDecimal totalAmount;
    private LocalDate dueDate;
    private List<FeeStructureItemDto> items;
}
