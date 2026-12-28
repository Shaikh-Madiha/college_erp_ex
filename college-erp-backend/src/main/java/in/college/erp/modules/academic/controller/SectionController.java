package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.SectionDto;
import in.college.erp.modules.academic.dto.SectionRequest;
import in.college.erp.modules.academic.service.SectionService;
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
@RequestMapping("/api/v1/sections")
@RequiredArgsConstructor
@Tag(name = "Academic - Class Sections", description = "Endpoints for student cohort class and lab sections.")
@SecurityRequirement(name = "BearerAuth")
public class SectionController {

    private final SectionService sectionService;
    private final in.college.erp.modules.institution.service.InstitutionIsolationService isolationService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_READ') or hasAuthority('SECTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List sections", description = "Retrieve paginated list of active student sections filtered by semester or college.")
    public ResponseEntity<ApiResponse<PagedResponse<SectionDto>>> getSections(
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "name") String sortBy,
            @RequestParam(required = false, defaultValue = "ASC") String sortDirection
    ) {
        PagedResponse<SectionDto> paged = semesterId != null
                ? sectionService.getSectionsBySemester(semesterId, page, size, sortBy, sortDirection)
                : sectionService.getSectionsByCollege(isolationService.resolveEffectiveCollegeId(collegeId), page, size, sortBy, sortDirection);
        return ResponseEntity.ok(ApiResponse.ok(paged));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_READ') or hasAuthority('SECTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get section by UUID", description = "Retrieve specific section details by public UUID.")
    public ResponseEntity<ApiResponse<SectionDto>> getSection(@PathVariable UUID publicId) {
        SectionDto dto = sectionService.getSectionByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_READ') or hasAuthority('SECTION_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get section by internal ID", description = "Retrieve specific section details by internal numeric ID.")
    public ResponseEntity<ApiResponse<SectionDto>> getSectionById(@PathVariable Long id) {
        SectionDto dto = sectionService.getSectionById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_WRITE') or hasAuthority('SECTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create class section", description = "Add a student cohort section to a semester.")
    public ResponseEntity<ApiResponse<SectionDto>> createSection(@Valid @RequestBody SectionRequest request) {
        SectionDto created = sectionService.createSection(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Class section created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_WRITE') or hasAuthority('SECTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Update class section", description = "Update class section details.")
    public ResponseEntity<ApiResponse<SectionDto>> updateSection(
            @PathVariable UUID publicId,
            @Valid @RequestBody SectionRequest request
    ) {
        SectionDto updated = sectionService.updateSection(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Class section updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('SEMESTER_WRITE') or hasAuthority('SECTION_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Delete class section", description = "Soft delete a class section.")
    public ResponseEntity<ApiResponse<Void>> deleteSection(@PathVariable UUID publicId) {
        sectionService.deleteSection(publicId);
        return ResponseEntity.ok(ApiResponse.message("Section deleted successfully"));
    }
}
