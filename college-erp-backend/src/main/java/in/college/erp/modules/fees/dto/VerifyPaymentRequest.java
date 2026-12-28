package in.college.erp.modules.fees.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyPaymentRequest {
    @NotBlank(message = "Verification status is required (VERIFIED or REJECTED)")
    private String verifiedStatus;

    @Size(max = 255)
    private String remarks;
}
