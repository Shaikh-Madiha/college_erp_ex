package in.college.erp.modules.institution.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.institution.dto.CampusDto;
import in.college.erp.modules.institution.dto.CampusRequest;
import in.college.erp.modules.institution.service.CampusService;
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
@RequestMapping("/api/v1/campuses")
@RequiredArgsConstructor
@Tag(name = "Institution - Campus Management", description = "Endpoints for managing branch campuses.")
@SecurityRequirement(name = "BearerAuth")
public class CampusController {

    private final CampusService campusService;
    private final in.college.erp.modules.institution.service.InstitutionIsolationService isolationService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List campuses for college", description = "Retrieve list of active campuses for a college.")
    public ResponseEntity<ApiResponse<List<CampusDto>>> getCampuses(
            @RequestParam(required = false) Long collegeId
    ) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        List<CampusDto> campuses = campusService.getCampusesByCollege(effectiveCollegeId);
        return ResponseEntity.ok(ApiResponse.ok(campuses));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get campus by public UUID", description = "Retrieve single campus details.")
    public ResponseEntity<ApiResponse<CampusDto>> getCampus(@PathVariable UUID publicId) {
        CampusDto campus = campusService.getCampusByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(campus));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get campus by internal ID", description = "Retrieve single campus details by internal numeric ID.")
    public ResponseEntity<ApiResponse<CampusDto>> getCampusById(@PathVariable Long id) {
        CampusDto campus = campusService.getCampusById(id);
        return ResponseEntity.ok(ApiResponse.ok(campus));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create campus", description = "Add a new campus facility to a college.")
    public ResponseEntity<ApiResponse<CampusDto>> createCampus(@Valid @RequestBody CampusRequest request) {
        CampusDto created = campusService.createCampus(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Campus created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Update campus", description = "Update campus metadata.")
    public ResponseEntity<ApiResponse<CampusDto>> updateCampus(
            @PathVariable UUID publicId,
            @Valid @RequestBody CampusRequest request
    ) {
        CampusDto updated = campusService.updateCampus(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Campus updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Delete campus", description = "Soft delete a campus facility.")
    public ResponseEntity<ApiResponse<Void>> deleteCampus(@PathVariable UUID publicId) {
        campusService.deleteCampus(publicId);
        return ResponseEntity.ok(ApiResponse.message("Campus deleted successfully"));
    }
}
