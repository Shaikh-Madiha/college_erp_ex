package in.college.erp.modules.fees.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentFeeDueDto {
    private Long id;
    private UUID publicId;
    private Long studentId;
    private String studentEnrolmentNo;
    private String studentName;
    private String studentEmail;
    private Long feeStructureId;
    private String feeStructureName;
    private Long academicYearId;
    private String academicYearName;
    private Integer semesterNumber;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal dueAmount;
    private BigDecimal discountAmount;
    private BigDecimal scholarshipAmount;
    private BigDecimal lateFeeAmount;
    private String installmentPlan;
    private String discountReason;
    private String status;
    private LocalDate dueDate;
}
