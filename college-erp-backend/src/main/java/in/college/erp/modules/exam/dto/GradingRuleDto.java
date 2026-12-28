package in.college.erp.modules.exam.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class GradingRuleDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    private BigDecimal minPercentage;

    @NotBlank
    private String gradeLetter;

    @NotNull
    @Min(0)
    @Max(10)
    private Integer gradePoint;

    @Builder.Default
    private Boolean isPassing = true;

    private String description;
}
