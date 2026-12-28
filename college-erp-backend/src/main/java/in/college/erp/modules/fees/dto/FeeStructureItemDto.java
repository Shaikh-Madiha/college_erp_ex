package in.college.erp.modules.fees.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeStructureItemDto {
    private Long id;
    private UUID publicId;
    private Long feeHeadId;
    private String feeHeadCode;
    private String feeHeadName;
    private BigDecimal amount;
}
