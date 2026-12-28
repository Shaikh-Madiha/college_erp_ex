package in.college.erp.modules.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkMarksEntryRequest {
    @NotNull(message = "Course Exam ID is required")
    private Long courseExamId;

    @NotEmpty(message = "Marks entries cannot be empty")
    @Valid
    private List<MarkEntryItem> entries;
}
