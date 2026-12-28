package in.college.erp.modules.exam.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.institution.entity.College;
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

import java.time.LocalDate;

@Entity
@Table(name = "exam_terms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"college", "academicYear"})
public class ExamTerm extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Builder.Default
    @Column(name = "term_type", length = 50, nullable = false)
    private String termType = "END_TERM"; // INTERNAL, MID_TERM, END_TERM, PRACTICAL

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Builder.Default
    @Column(name = "status", length = 30, nullable = false)
    private String status = "SCHEDULED"; // SCHEDULED, ONGOING, COMPLETED, PUBLISHED
}
