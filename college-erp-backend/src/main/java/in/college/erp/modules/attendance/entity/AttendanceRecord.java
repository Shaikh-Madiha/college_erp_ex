package in.college.erp.modules.attendance.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import in.college.erp.modules.student.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "attendance_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"session", "student"})
public class AttendanceRecord extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Builder.Default
    @Column(name = "status", length = 20, nullable = false)
    private String status = "ABSENT"; // PRESENT, ABSENT, LATE, ON_DUTY

    @Column(name = "remarks", length = 255)
    private String remarks;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
