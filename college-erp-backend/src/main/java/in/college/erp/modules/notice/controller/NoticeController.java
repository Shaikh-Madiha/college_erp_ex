package in.college.erp.modules.notice.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.notice.dto.NoticeDto;
import in.college.erp.modules.notice.dto.NoticeRequest;
import in.college.erp.modules.notice.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notices")
@RequiredArgsConstructor
@Tag(name = "Institutional Notices & Circulars", description = "Publish and view college-scoped announcements and academic alerts.")
@SecurityRequirement(name = "BearerAuth")
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List active notices", description = "Retrieve active college notices filtered by category and target role.")
    public ResponseEntity<ApiResponse<PagedResponse<NoticeDto>>> getNotices(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String targetRole,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(noticeService.getNotices(collegeId, category, targetRole, page, size)));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Publish notice", description = "Create a new institutional notice or circular.")
    public ResponseEntity<ApiResponse<NoticeDto>> createNotice(@Valid @RequestBody NoticeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(noticeService.createNotice(request), "Notice published successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Update notice", description = "Update notice details.")
    public ResponseEntity<ApiResponse<NoticeDto>> updateNotice(
            @PathVariable UUID publicId,
            @Valid @RequestBody NoticeRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(noticeService.updateNotice(publicId, request), "Notice updated successfully"));
    }

    @PatchMapping("/{publicId}/pin")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Toggle pin", description = "Pin or unpin a notice on the institutional board.")
    public ResponseEntity<ApiResponse<NoticeDto>> togglePin(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(noticeService.togglePin(publicId), "Notice pin updated"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Delete notice", description = "Soft delete a notice.")
    public ResponseEntity<ApiResponse<Void>> deleteNotice(@PathVariable UUID publicId) {
        noticeService.deleteNotice(publicId);
        return ResponseEntity.ok(ApiResponse.message("Notice deleted successfully"));
    }
}
