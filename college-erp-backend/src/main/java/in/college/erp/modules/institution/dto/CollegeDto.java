package in.college.erp.modules.institution.dto;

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
public class CollegeDto {

    private Long id;
    private UUID publicId;
    private String tenantId;
    private Long universityId;
    private String universityCode;
    private String universityName;
    private String code;
    private String name;
    private String district;
    private String city;
    private String address;
    private String institutionType;
    private String status;
    private String email;
    private String phone;
    private String website;
    private String sourceUrl;
    private Integer attendanceThreshold;
    private String gradingScale;
    private Boolean allowLateSubmission;
    private Integer lateSubmissionPenaltyPercent;
    private Boolean enableOnlineExamProctoring;
    private String activeAcademicSession;
    private Instant createdAt;
    private Instant updatedAt;
}
