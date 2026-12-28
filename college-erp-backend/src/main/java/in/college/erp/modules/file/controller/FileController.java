package in.college.erp.modules.file.controller;

import in.college.erp.modules.file.service.FileStorageService;
import in.college.erp.modules.student.service.StudentAccessGuard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Tag(name = "File Storage & Serving", description = "Serve uploaded student photos, admission documents, and academic files.")
@SecurityRequirement(name = "BearerAuth")
public class FileController {

    private static final String PREFIX = "/api/v1/files/";

    private final FileStorageService fileStorageService;
    private final StudentAccessGuard studentAccessGuard;

    @GetMapping("/**")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Serve stored file", description = "Download or preview stored file with student ownership and institution isolation.")
    public ResponseEntity<byte[]> getFile(HttpServletRequest request) {
        String uri = request.getRequestURI();
        int idx = uri.indexOf(PREFIX);
        String rawPath = idx >= 0 ? uri.substring(idx + PREFIX.length()) : "";
        String objectName = fileStorageService.sanitizeObjectName(rawPath);

        // Enforce student ownership & institution isolation for student-scoped assets
        if (objectName.startsWith("students/")) {
            String[] segments = objectName.split("/");
            if (segments.length >= 2) {
                try {
                    UUID studentPublicId = UUID.fromString(segments[1]);
                    studentAccessGuard.assertOwnsStudentPublicId(studentPublicId);
                } catch (IllegalArgumentException ignored) {
                    // Non-UUID path segment under students/ falls through to storage lookup
                }
            }
        }

        FileStorageService.StoredFile stored = fileStorageService.load(objectName);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(stored.contentType()));
        headers.setContentDisposition(
                ContentDisposition.inline()
                        .filename(stored.filename(), StandardCharsets.UTF_8)
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(stored.content());
    }
}
