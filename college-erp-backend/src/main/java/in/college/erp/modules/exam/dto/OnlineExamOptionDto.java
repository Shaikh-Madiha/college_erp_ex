package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnlineExamOptionDto {
    private Long id;
    private Long questionId;
    private String optionText;
    private Boolean isCorrect;
    private Integer orderSeq;
}
