package in.college.erp.modules.exam.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Program;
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
@Table(name = "student_sgpa_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"student", "program", "academicYear"})
public class StudentSgpaRecord extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "semester_number", nullable = false)
    private Integer semesterNumber;

    @Builder.Default
    @Column(name = "total_credits", nullable = false)
    private Integer totalCredits = 0;

    @Builder.Default
    @Column(name = "earned_credits", nullable = false)
    private Integer earnedCredits = 0;

    @Builder.Default
    @Column(name = "sgpa", precision = 4, scale = 2, nullable = false)
    private BigDecimal sgpa = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "cgpa", precision = 4, scale = 2, nullable = false)
    private BigDecimal cgpa = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "status", length = 30, nullable = false)
    private String status = "PASS"; // PASS, FAIL, PROMOTED, WITHHELD
}
