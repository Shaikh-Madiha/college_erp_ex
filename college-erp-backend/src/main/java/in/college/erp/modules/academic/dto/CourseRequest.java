package in.college.erp.modules.academic.dto;

import jakarta.validation.constraints.Min;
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
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseRequest {

    @NotNull(message = "Department ID is mandatory")
    private Long departmentId;

    private Long programId;

    @NotBlank(message = "Course code is mandatory")
    @Size(max = 50, message = "Course code must not exceed 50 characters")
    private String code;

    @NotBlank(message = "Course name is mandatory")
    @Size(max = 255, message = "Course name must not exceed 255 characters")
    private String name;

    @NotNull(message = "Credits are mandatory")
    @Min(value = 1, message = "Credits must be at least 1")
    private Integer credits;

    private String courseType;

    private Integer semesterNumber;

    private String syllabus;
}
