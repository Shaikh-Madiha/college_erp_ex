package in.college.erp.modules.institution.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.institution.dto.CollegeDto;
import in.college.erp.modules.institution.dto.UniversityDto;
import in.college.erp.modules.institution.dto.UniversityRequest;
import in.college.erp.modules.institution.entity.UniversityType;
import in.college.erp.modules.institution.service.UniversityService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/universities")
@RequiredArgsConstructor
@Tag(name = "Institution - University Master", description = "Endpoints for managing global university master records and college affiliations.")
@SecurityRequirement(name = "BearerAuth")
public class UniversityController {

    private final UniversityService universityService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List universities", description = "Retrieve universities with optional state, type, and district filters.")
    public ResponseEntity<ApiResponse<List<UniversityDto>>> listUniversities(
            @RequestParam(required = false) String state,
            @RequestParam(required = false) UniversityType universityType,
            @RequestParam(required = false) String district,
            @RequestParam(required = false, defaultValue = "false") boolean activeOnly
    ) {
        return ResponseEntity.ok(ApiResponse.ok(universityService.getUniversities(state, universityType, district, activeOnly)));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get university by public UUID")
    public ResponseEntity<ApiResponse<UniversityDto>> getUniversity(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(universityService.getUniversityByPublicId(publicId)));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get university by internal ID")
    public ResponseEntity<ApiResponse<UniversityDto>> getUniversityById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(universityService.getUniversityById(id)));
    }

    @GetMapping("/{id}/colleges")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List affiliated institutes for a university")
    public ResponseEntity<ApiResponse<List<CollegeDto>>> getAffiliatedColleges(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(universityService.getAffiliatedColleges(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Create university", description = "Add a new university master record (Super Admin only).")
    public ResponseEntity<ApiResponse<UniversityDto>> createUniversity(@Valid @RequestBody UniversityRequest request) {
        UniversityDto created = universityService.createUniversity(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "University created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Update university", description = "Update university master metadata (Super Admin only).")
    public ResponseEntity<ApiResponse<UniversityDto>> updateUniversity(
            @PathVariable UUID publicId,
            @Valid @RequestBody UniversityRequest request
    ) {
        UniversityDto updated = universityService.updateUniversity(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "University updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Deactivate university", description = "Mark a university record inactive (Super Admin only).")
    public ResponseEntity<ApiResponse<Void>> deactivateUniversity(@PathVariable UUID publicId) {
        universityService.deactivateUniversity(publicId);
        return ResponseEntity.ok(ApiResponse.message("University deactivated successfully"));
    }
}
