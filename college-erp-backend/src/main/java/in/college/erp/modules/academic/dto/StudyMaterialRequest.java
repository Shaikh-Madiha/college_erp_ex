package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudyMaterialRequest {

    private Long unitId;

    @NotBlank(message = "Title is required")
    private String title;

    private String materialType;

    @NotBlank(message = "File URL is required")
    private String fileUrl;

    private Long fileSizeBytes;

    private Long uploadedByFacultyId;
}
