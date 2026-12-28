package in.college.erp.modules.institution.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.institution.dto.CollegeDto;
import in.college.erp.modules.institution.dto.CollegeRequest;
import in.college.erp.modules.institution.service.CollegeService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/colleges")
@RequiredArgsConstructor
@Tag(name = "Institution - College Management", description = "Endpoints for managing institutional college entities.")
@SecurityRequirement(name = "BearerAuth")
public class CollegeController {

    private final CollegeService collegeService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List all colleges", description = "Retrieve list of all active colleges.")
    public ResponseEntity<ApiResponse<List<CollegeDto>>> getAllColleges() {
        List<CollegeDto> colleges = collegeService.getAllColleges();
        return ResponseEntity.ok(ApiResponse.ok(colleges));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get college by public UUID", description = "Retrieve single college details by public UUID.")
    public ResponseEntity<ApiResponse<CollegeDto>> getCollege(@PathVariable UUID publicId) {
        CollegeDto college = collegeService.getCollegeByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(college));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get college by internal ID", description = "Retrieve single college details by internal numeric ID.")
    public ResponseEntity<ApiResponse<CollegeDto>> getCollegeById(@PathVariable Long id) {
        CollegeDto college = collegeService.getCollegeById(id);
        return ResponseEntity.ok(ApiResponse.ok(college));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Create college", description = "Provision a college/institute under a tenant (Super Admin only).")
    public ResponseEntity<ApiResponse<CollegeDto>> createCollege(@Valid @RequestBody CollegeRequest request) {
        CollegeDto created = collegeService.createCollege(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "College created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN')")
    @Operation(summary = "Update college", description = "Update college metadata.")
    public ResponseEntity<ApiResponse<CollegeDto>> updateCollege(
            @PathVariable UUID publicId,
            @Valid @RequestBody CollegeRequest request
    ) {
        CollegeDto updated = collegeService.updateCollege(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "College updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Delete college", description = "Soft delete a college entity (Super Admin only).")
    public ResponseEntity<ApiResponse<Void>> deleteCollege(@PathVariable UUID publicId) {
        collegeService.deleteCollege(publicId);
        return ResponseEntity.ok(ApiResponse.message("College deleted successfully"));
    }
}
