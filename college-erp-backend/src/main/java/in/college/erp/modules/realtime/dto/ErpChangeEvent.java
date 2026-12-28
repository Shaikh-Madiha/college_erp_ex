package in.college.erp.modules.realtime.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErpChangeEvent {
    private String eventId;
    private String entityType;     // COLLEGE, DEPARTMENT, USER, ROLE, ADMIN, FACULTY, STUDENT, ATTENDANCE, EXAM, MARKS, NOTICE, ALLOCATION, SETTINGS
    private String action;         // CREATED, UPDATED, DELETED
    private Long entityId;
    private UUID entityPublicId;
    private String tenantId;
    private Long collegeId;
    private Long departmentId;
    private Long courseId;
    private Long sectionId;
    private Long studentUserId;
    private Long facultyUserId;
    private String actorUsername;
    private String summary;
    private Instant timestamp;
}
