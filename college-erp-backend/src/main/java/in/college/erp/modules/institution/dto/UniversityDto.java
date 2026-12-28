package in.college.erp.modules.institution.dto;

import in.college.erp.modules.institution.entity.UniversityType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UniversityDto {

    private Long id;
    private UUID publicId;
    private String universityName;
    private String universityCode;
    private String state;
    private String district;
    private UniversityType universityType;
    private String website;
    private String sourceUrl;
    private Boolean isActive;
    private long collegesCount;
    private Instant createdAt;
    private Instant updatedAt;
}
