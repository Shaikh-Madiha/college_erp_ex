package in.college.erp.modules.fees.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeReceiptDto {
    private String receiptNumber;
    private UUID paymentPublicId;
    private Instant paymentDate;
    private String collegeName;
    private String collegeAddress;
    private String collegeEmail;
    private String studentName;
    private String enrolmentNo;
    private String rollNumber;
    private String programName;
    private Integer semesterNumber;
    private String feeStructureName;
    private List<FeeStructureItemDto> breakdown;
    private BigDecimal totalFeeAmount;
    private BigDecimal discountAmount;
    private BigDecimal scholarshipAmount;
    private BigDecimal lateFeeAmount;
    private BigDecimal amountPaidThisTransaction;
    private BigDecimal totalPaidTillDate;
    private BigDecimal remainingBalance;
    private String paymentMode;
    private String transactionReference;
    private String status;
    private String verifiedStatus;
}
