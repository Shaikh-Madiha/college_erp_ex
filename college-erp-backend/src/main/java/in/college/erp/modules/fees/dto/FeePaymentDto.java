package in.college.erp.modules.fees.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeePaymentDto {
    private Long id;
    private UUID publicId;
    private Long studentFeeDueId;
    private Long studentId;
    private String studentName;
    private String studentEnrolmentNo;
    private String receiptNumber;
    private BigDecimal amountPaid;
    private Instant paymentDate;
    private String paymentMode;
    private String transactionReference;
    private String status;
    private String verifiedStatus;
    private BigDecimal refundAmount;
    private String refundReason;
    private Instant refundedAt;
    private Integer installmentNumber;
    private String remarks;
}
