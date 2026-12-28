package in.college.erp.modules.academic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudyMaterialDto {
    private Long id;
    private UUID publicId;
    private Long unitId;
    private String title;
    private String materialType;
    private String fileUrl;
    private Long fileSizeBytes;
    private Long uploadedByFacultyId;
    private String uploadedByFacultyName;
}
