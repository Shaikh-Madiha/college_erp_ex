package in.college.erp.modules.fees.dto;

import jakarta.validation.constraints.DecimalMin;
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
public class ApplyDueAdjustmentRequest {
    @DecimalMin(value = "0.00", message = "Discount amount cannot be negative")
    private BigDecimal discountAmount;

    @DecimalMin(value = "0.00", message = "Scholarship amount cannot be negative")
    private BigDecimal scholarshipAmount;

    @DecimalMin(value = "0.00", message = "Late fee amount cannot be negative")
    private BigDecimal lateFeeAmount;

    @Size(max = 255)
    private String reason;
}
