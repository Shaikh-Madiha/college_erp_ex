package in.college.erp.modules.exam.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.faculty.entity.Faculty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "online_exams")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"course", "section", "faculty", "questions"})
public class OnlineExam extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "section_id")
    private Section section;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @Column(name = "title", length = 200, nullable = false)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Builder.Default
    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes = 60;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Builder.Default
    @Column(name = "total_marks", precision = 5, scale = 2, nullable = false)
    private BigDecimal totalMarks = BigDecimal.valueOf(100.00);

    @Builder.Default
    @Column(name = "pass_marks", precision = 5, scale = 2, nullable = false)
    private BigDecimal passMarks = BigDecimal.valueOf(40.00);

    @Builder.Default
    @Column(name = "status", length = 20, nullable = false)
    private String status = "DRAFT";

    @Builder.Default
    @OneToMany(mappedBy = "onlineExam", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderSeq ASC")
    private List<OnlineExamQuestion> questions = new ArrayList<>();
}
