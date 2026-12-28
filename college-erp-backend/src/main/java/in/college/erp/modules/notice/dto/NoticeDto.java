package in.college.erp.modules.notice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NoticeDto {
    private Long id;
    private UUID publicId;
    private Long collegeId;
    private String collegeName;
    private String title;
    private String content;
    private String category;
    private String targetRole;
    private boolean pinned;
    private Instant publishedAt;
    private Instant expiresAt;
    private String createdBy;
    private Instant createdAt;
}
