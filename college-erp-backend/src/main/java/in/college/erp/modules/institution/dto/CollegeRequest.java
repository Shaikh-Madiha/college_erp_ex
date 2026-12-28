package in.college.erp.modules.institution.dto;

import jakarta.validation.constraints.NotBlank;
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
public class CollegeRequest {

    @NotBlank(message = "College code is required")
    @Size(max = 50, message = "College code cannot exceed 50 characters")
    private String code;

    @NotBlank(message = "College name is required")
    @Size(max = 255, message = "College name cannot exceed 255 characters")
    private String name;

    private String address;

    @Size(max = 100, message = "District cannot exceed 100 characters")
    private String district;

    @Size(max = 100, message = "City cannot exceed 100 characters")
    private String city;

    @Size(max = 30, message = "Institution type cannot exceed 30 characters")
    private String institutionType;

    @Size(max = 20, message = "Status cannot exceed 20 characters")
    private String status;

    private String email;

    private String phone;

    private String website;

    @Size(max = 500, message = "Source URL cannot exceed 500 characters")
    private String sourceUrl;

    private Long universityId;

    private String tenantId;
}
