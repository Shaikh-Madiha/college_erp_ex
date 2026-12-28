package in.college.erp.modules.institution.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "colleges")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"university", "campuses", "departments", "rooms"})
public class College extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", referencedColumnName = "tenant_id", insertable = false, updatable = false, nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "university_id")
    private University university;

    @PrePersist
    @PreUpdate
    private void synchronizeTenantId() {
        if (tenant == null || tenant.getTenantId() == null) {
            throw new IllegalStateException("A College must be associated with a Tenant");
        }
        setTenantId(tenant.getTenantId());
    }

    @Column(name = "code", length = 50, nullable = false, unique = true)
    private String code;

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "district", length = 100)
    private String district;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "institution_type", length = 30)
    private String institutionType;

    @Builder.Default
    @Column(name = "status", length = 20, nullable = false)
    private String status = "ACTIVE";

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "website", length = 255)
    private String website;

    @Column(name = "source_url", length = 500)
    private String sourceUrl;

    @Builder.Default
    @Column(name = "attendance_threshold", nullable = false)
    private Integer attendanceThreshold = 75;

    @Builder.Default
    @Column(name = "grading_scale", length = 40, nullable = false)
    private String gradingScale = "10_POINT_UGC";

    @Builder.Default
    @Column(name = "allow_late_submission", nullable = false)
    private Boolean allowLateSubmission = true;

    @Builder.Default
    @Column(name = "late_submission_penalty_percent", nullable = false)
    private Integer lateSubmissionPenaltyPercent = 10;

    @Builder.Default
    @Column(name = "enable_online_exam_proctoring", nullable = false)
    private Boolean enableOnlineExamProctoring = true;

    @Builder.Default
    @Column(name = "active_academic_session", length = 50)
    private String activeAcademicSession = "2026-2027";

    @Builder.Default
    @OneToMany(mappedBy = "college", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Campus> campuses = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "college", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Department> departments = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "college", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Room> rooms = new ArrayList<>();
}
