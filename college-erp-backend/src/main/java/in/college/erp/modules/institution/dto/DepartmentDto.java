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
public class DepartmentDto {

    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeCode;
    private String collegeName;
    private Long universityId;
    private String universityCode;
    private String universityName;
    private String code;
    private String name;
    private Long hodUserId;
    private String hodName;
    private Instant createdAt;
    private Instant updatedAt;
}
