package in.college.erp.modules.notice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoticeRequest {
    private Long collegeId;

    @NotBlank(message = "Notice title is required")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Notice content is required")
    private String content;

    private String category = "GENERAL";
    private String targetRole = "ALL";
    private boolean pinned = false;
    private Instant expiresAt;
}
