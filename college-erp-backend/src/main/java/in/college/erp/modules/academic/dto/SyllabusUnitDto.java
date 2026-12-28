package in.college.erp.modules.academic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SyllabusUnitDto {
    private Long id;
    private UUID publicId;
    private Long courseId;
    private Integer unitNumber;
    private String title;
    private String description;
    private Integer hoursAllocated;
    @Builder.Default
    private List<StudyMaterialDto> materials = new ArrayList<>();
}
