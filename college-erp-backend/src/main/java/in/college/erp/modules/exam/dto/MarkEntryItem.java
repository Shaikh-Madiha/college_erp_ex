package in.college.erp.modules.exam.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarkEntryItem {
    @NotNull(message = "Student ID is required")
    private Long studentId;

    private BigDecimal marksObtained;

    @Builder.Default
    private Boolean isAbsent = false;

    private BigDecimal moderatedMarks;

    private String remarks;
}
