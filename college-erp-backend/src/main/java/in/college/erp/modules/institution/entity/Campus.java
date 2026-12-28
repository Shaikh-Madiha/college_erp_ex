package in.college.erp.modules.institution.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "campuses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = "college")
public class Campus extends BaseAuditableEntity {

    /**
     * Owning College relationship.
     * The database migration V4 defines composite foreign key:
     * fk_campuses_college_tenant (college_id, tenant_id) REFERENCES colleges (id, tenant_id).
     * In JPA, college_id references the primary key colleges(id). To maintain consistency with
     * BaseAuditableEntity's tenantId property and satisfy the composite database constraint,
     * synchronizeTenantId() automatically keeps campuses.tenant_id in sync with colleges.tenant_id.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @PrePersist
    @PreUpdate
    private void synchronizeTenantId() {
        if (college == null || college.getTenantId() == null) {
            throw new IllegalStateException("A Campus must be associated with a College that belongs to a Tenant");
        }
        setTenantId(college.getTenantId());
    }

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "location", length = 255)
    private String location;
}
