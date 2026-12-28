package in.college.erp.modules.institution.dto;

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
public class CampusRequest {

    @NotNull(message = "College ID is required")
    private Long collegeId;

    @NotBlank(message = "Campus name is required")
    @Size(max = 255, message = "Campus name cannot exceed 255 characters")
    private String name;

    private String location;
}
