package in.college.erp.modules.fees.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollectFeePaymentRequest {
    @NotNull(message = "Student Fee Due ID is required")
    private Long studentFeeDueId;

    @NotNull(message = "Amount paid is required")
    @Positive(message = "Payment amount must be greater than zero")
    private BigDecimal amountPaid;

    @Builder.Default
    @Size(max = 30)
    private String paymentMode = "ONLINE"; // Gateway modes remain rejected until verified through an integration.

    @Size(max = 100)
    private String transactionReference;

    @Size(max = 255)
    private String remarks;

    @Size(max = 100)
    private String idempotencyKey;

    private Integer installmentNumber;
}
