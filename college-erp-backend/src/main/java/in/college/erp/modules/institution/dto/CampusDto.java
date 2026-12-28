package in.college.erp.modules.institution.dto;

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
public class CampusDto {

    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeCode;
    private String name;
    private String location;
    private Instant createdAt;
}
