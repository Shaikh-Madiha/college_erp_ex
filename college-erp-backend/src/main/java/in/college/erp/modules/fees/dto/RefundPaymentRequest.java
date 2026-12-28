package in.college.erp.modules.fees.dto;

import jakarta.validation.constraints.NotBlank;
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
public class RefundPaymentRequest {
    @Positive(message = "Refund amount must be positive")
    private BigDecimal refundAmount;

    @NotBlank(message = "Refund reason is required")
    @Size(max = 255)
    private String reason;
}
