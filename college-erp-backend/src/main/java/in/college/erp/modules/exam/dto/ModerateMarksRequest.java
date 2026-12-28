package in.college.erp.modules.exam.dto;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModerateMarksRequest {
    @Valid
    private List<MarkEntryItem> adjustments;
    private String remarks;
}
