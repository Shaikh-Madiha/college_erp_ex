package in.college.erp.modules.institution.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Global master entity representing a statutory/recognized University.
 * Deliberately does NOT extend BaseAuditableEntity and has no tenant_id:
 * university affiliation is separate from Tenant ownership.
 */
@Entity
@Table(name = "universities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"colleges"})
public class University implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Builder.Default
    @Column(name = "public_id", nullable = false, updatable = false, unique = true)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "university_name", length = 255, nullable = false)
    private String universityName;

    @Column(name = "university_code", length = 50, nullable = false, unique = true)
    private String universityCode;

    @Builder.Default
    @Column(name = "state", length = 100, nullable = false)
    private String state = "Gujarat";

    @Column(name = "district", length = 100, nullable = false)
    private String district;

    @Enumerated(EnumType.STRING)
    @Column(name = "university_type", length = 20, nullable = false)
    private UniversityType universityType;

    @Column(name = "website", length = 255)
    private String website;

    @Column(name = "source_url", length = 500)
    private String sourceUrl;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "university", fetch = FetchType.LAZY)
    private List<College> colleges = new ArrayList<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        University that = (University) o;
        return publicId != null && publicId.equals(that.publicId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(publicId);
    }
}
