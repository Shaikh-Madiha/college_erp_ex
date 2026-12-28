package in.college.erp.modules.fees.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeStatsDto {
    private BigDecimal totalCollected;
    private BigDecimal totalPending;
    private long totalPaidStudents;
    private long totalPendingStudents;
    private long totalOverdueStudents;
    private long totalTransactions;
}
