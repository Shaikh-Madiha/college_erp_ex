package in.college.erp.modules.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnlineExamQuestionDto {
    private Long id;
    private Long onlineExamId;
    private String questionText;
    private String questionType;
    private BigDecimal marks;
    private Integer orderSeq;
    @Builder.Default
    private List<OnlineExamOptionDto> options = new ArrayList<>();
}
