package in.college.erp.modules.academic.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import in.college.erp.modules.faculty.entity.Faculty;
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

@Entity
@Table(name = "study_materials")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"unit", "uploadedByFaculty"})
public class StudyMaterial extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unit_id", nullable = false)
    private SyllabusUnit unit;

    @Column(name = "title", length = 200, nullable = false)
    private String title;

    @Builder.Default
    @Column(name = "material_type", length = 50, nullable = false)
    private String materialType = "DOCUMENT";

    @Column(name = "file_url", length = 500, nullable = false)
    private String fileUrl;

    @Builder.Default
    @Column(name = "file_size_bytes")
    private Long fileSizeBytes = 0L;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_faculty_id")
    private Faculty uploadedByFaculty;
}
