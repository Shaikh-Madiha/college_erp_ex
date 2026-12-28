package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.SemesterDto;
import in.college.erp.modules.academic.dto.SemesterRequest;
import in.college.erp.modules.academic.service.SemesterService;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/semesters")
@RequiredArgsConstructor
@Tag(name = "Academic - Semesters & Terms", description = "Endpoints for academic semester and term management.")
@SecurityRequirement(name = "BearerAuth")
public class SemesterController {

    private final SemesterService semesterService;
    private final in.college.erp.modules.institution.service.InstitutionIsolationService isolationService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List semesters", description = "Retrieve paginated list of semesters filtered by program or college.")
    public ResponseEntity<ApiResponse<PagedResponse<SemesterDto>>> getSemesters(
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "semesterNumber") String sortBy,
            @RequestParam(required = false, defaultValue = "ASC") String sortDirection
    ) {
        PagedResponse<SemesterDto> paged;
        if (programId != null) {
            paged = semesterService.getSemestersByProgram(programId, page, size, sortBy, sortDirection);
        } else {
            Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
            paged = semesterService.getSemestersByCollege(effectiveCollegeId, page, size, sortBy, sortDirection);
        }
        return ResponseEntity.ok(ApiResponse.ok(paged));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get semester by UUID", description = "Retrieve semester details by public UUID.")
    public ResponseEntity<ApiResponse<SemesterDto>> getSemester(@PathVariable UUID publicId) {
        SemesterDto dto = semesterService.getSemesterByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get semester by internal ID", description = "Retrieve semester details by internal numeric ID.")
    public ResponseEntity<ApiResponse<SemesterDto>> getSemesterById(@PathVariable Long id) {
        SemesterDto dto = semesterService.getSemesterById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create semester term", description = "Configure a semester term for a degree program.")
    public ResponseEntity<ApiResponse<SemesterDto>> createSemester(@Valid @RequestBody SemesterRequest request) {
        SemesterDto created = semesterService.createSemester(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Semester term created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Update semester term", description = "Update semester term details.")
    public ResponseEntity<ApiResponse<SemesterDto>> updateSemester(
            @PathVariable UUID publicId,
            @Valid @RequestBody SemesterRequest request
    ) {
        SemesterDto updated = semesterService.updateSemester(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Semester term updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Delete semester term", description = "Soft delete a semester term.")
    public ResponseEntity<ApiResponse<Void>> deleteSemester(@PathVariable UUID publicId) {
        semesterService.deleteSemester(publicId);
        return ResponseEntity.ok(ApiResponse.message("Semester deleted successfully"));
    }
}
