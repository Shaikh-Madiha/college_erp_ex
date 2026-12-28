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
public class ProgramDto {

    private Long id;
    private UUID publicId;
    private Long departmentId;
    private String departmentCode;
    private String departmentName;
    private String code;
    private String name;
    private String degreeType;
    private int durationYears;
    private int totalSemesters;
    private Instant createdAt;
}
