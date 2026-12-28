package in.college.erp.modules.academic.dto;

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
public class BranchDto {

    private Long id;
    private UUID publicId;
    private Long programId;
    private String programCode;
    private String code;
    private String name;
    private Instant createdAt;
}
