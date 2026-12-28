package in.college.erp.modules.exam.dto;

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
public class StudentExamMarkDto {
    private Long id;
    private UUID publicId;
    private Long courseExamId;
    private Long studentId;
    private String studentEnrolmentNo;
    private String studentRollNumber;
    private String studentName;
    private BigDecimal marksObtained;
    private Boolean isAbsent;
    private BigDecimal moderatedMarks;
    private Integer gradePoint;
    private String gradeLetter;
    private String remarks;
}
