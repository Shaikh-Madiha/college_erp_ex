package in.college.erp.modules.fees.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateInstallmentPlanRequest {
    @Min(value = 2, message = "Installment count must be at least 2")
    @Max(value = 6, message = "Installment count cannot exceed 6")
    private int installmentCount;
}
