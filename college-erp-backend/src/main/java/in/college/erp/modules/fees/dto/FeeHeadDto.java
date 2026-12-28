package in.college.erp.modules.fees.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeHeadDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String code;
    private String name;
    private String description;
}
