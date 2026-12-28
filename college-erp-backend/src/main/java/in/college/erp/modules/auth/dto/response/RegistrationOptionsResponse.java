package in.college.erp.modules.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationOptionsResponse {
    private List<RoleOption> roles;
    private List<UniversityOption> universities;
    private List<CollegeOption> colleges;
    private List<DepartmentOption> departments;
    private List<ProgramOption> programs;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RoleOption {
        private String code;
        private String label;
        private String description;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UniversityOption {
        private Long id;
        private String code;
        private String name;
        private String universityType;
        private String district;
        private String state;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class CollegeOption {
        private Long id;
        private Long universityId;
        private String code;
        private String name;
        private String district;
        private String city;
        private String institutionType;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DepartmentOption {
        private Long id;
        private Long collegeId;
        private String code;
        private String name;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ProgramOption {
        private Long id;
        private Long departmentId;
        private String code;
        private String name;
        private String degreeType;
        private int durationYears;
        private int totalSemesters;
    }
}
