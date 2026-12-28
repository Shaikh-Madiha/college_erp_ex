package in.college.erp.modules.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveGradingRulesRequest {
    private Long collegeId;

    @NotEmpty
    @Valid
    private List<GradingRuleDto> rules;
}
