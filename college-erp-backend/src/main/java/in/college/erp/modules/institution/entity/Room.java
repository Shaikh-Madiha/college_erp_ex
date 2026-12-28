package in.college.erp.modules.institution.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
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
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = "college")
public class Room extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(name = "room_number", length = 50, nullable = false)
    private String roomNumber;

    @Column(name = "building", length = 100)
    private String building;

    @Builder.Default
    @Column(name = "capacity", nullable = false)
    private int capacity = 60;

    @Builder.Default
    @Column(name = "room_type", length = 50, nullable = false)
    private String roomType = "CLASSROOM";
}
