package in.college.erp.modules.institution.dto;

import in.college.erp.modules.institution.entity.UniversityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UniversityRequest {

    @NotBlank(message = "University name is required")
    @Size(max = 255, message = "University name cannot exceed 255 characters")
    private String universityName;

    @NotBlank(message = "University code is required")
    @Size(max = 50, message = "University code cannot exceed 50 characters")
    private String universityCode;

    @Size(max = 100, message = "State cannot exceed 100 characters")
    private String state;

    @NotBlank(message = "District is required")
    @Size(max = 100, message = "District cannot exceed 100 characters")
    private String district;

    @NotNull(message = "University type is required")
    private UniversityType universityType;

    @Size(max = 255, message = "Website cannot exceed 255 characters")
    private String website;

    @Size(max = 500, message = "Source URL cannot exceed 500 characters")
    private String sourceUrl;

    private Boolean isActive;
}
