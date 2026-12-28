package in.college.erp.modules.exam.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import in.college.erp.modules.student.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Entity
@Table(name = "student_exam_marks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"courseExam", "student"})
public class StudentExamMark extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_exam_id", nullable = false)
    private CourseExam courseExam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Builder.Default
    @Column(name = "marks_obtained", precision = 5, scale = 2, nullable = false)
    private BigDecimal marksObtained = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "is_absent", nullable = false)
    private Boolean isAbsent = false;

    @Column(name = "moderated_marks", precision = 5, scale = 2)
    private BigDecimal moderatedMarks;

    @Builder.Default
    @Column(name = "grade_point", nullable = false)
    private Integer gradePoint = 0;

    @Builder.Default
    @Column(name = "grade_letter", length = 10, nullable = false)
    private String gradeLetter = "F"; // O, A+, A, B+, B, C, F, AB

    @Column(name = "remarks", length = 255)
    private String remarks;
}
