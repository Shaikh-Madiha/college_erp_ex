package in.college.erp.modules.exam.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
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

import java.math.BigDecimal;

@Entity
@Table(name = "grading_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = "college")
public class GradingRule extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(name = "min_percentage", precision = 5, scale = 2, nullable = false)
    private BigDecimal minPercentage;

    @Column(name = "grade_letter", length = 10, nullable = false)
    private String gradeLetter;

    @Column(name = "grade_point", nullable = false)
    private Integer gradePoint;

    @Builder.Default
    @Column(name = "is_passing", nullable = false)
    private Boolean isPassing = true;

    @Column(name = "description", length = 100)
    private String description;
}
