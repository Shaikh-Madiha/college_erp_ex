package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.ProgramDto;
import in.college.erp.modules.academic.dto.ProgramRequest;
import in.college.erp.modules.academic.service.ProgramService;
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
@RequestMapping("/api/v1/programs")
@RequiredArgsConstructor
@Tag(name = "Academic - Degree Programs", description = "Endpoints for academic degree programs and curricula.")
@SecurityRequirement(name = "BearerAuth")
public class ProgramController {

    private final ProgramService programService;
    private final in.college.erp.modules.institution.service.InstitutionIsolationService isolationService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List programs", description = "Retrieve paginated degree programs filtered by department or college.")
    public ResponseEntity<ApiResponse<PagedResponse<ProgramDto>>> getPrograms(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "name") String sortBy,
            @RequestParam(required = false, defaultValue = "ASC") String sortDirection
    ) {
        PagedResponse<ProgramDto> paged;
        if (departmentId != null) {
            paged = programService.getProgramsByDepartment(departmentId, page, size, sortBy, sortDirection);
        } else {
            Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
            paged = programService.getProgramsByCollege(effectiveCollegeId, page, size, sortBy, sortDirection);
        }
        return ResponseEntity.ok(ApiResponse.ok(paged));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get program by UUID", description = "Retrieve specific degree program by public UUID.")
    public ResponseEntity<ApiResponse<ProgramDto>> getProgram(@PathVariable UUID publicId) {
        ProgramDto dto = programService.getProgramByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get program by internal ID", description = "Retrieve specific degree program by internal numeric ID.")
    public ResponseEntity<ApiResponse<ProgramDto>> getProgramById(@PathVariable Long id) {
        ProgramDto dto = programService.getProgramById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create degree program", description = "Add a new degree program under an academic department.")
    public ResponseEntity<ApiResponse<ProgramDto>> createProgram(@Valid @RequestBody ProgramRequest request) {
        ProgramDto created = programService.createProgram(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Degree program created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Update degree program", description = "Update degree program details.")
    public ResponseEntity<ApiResponse<ProgramDto>> updateProgram(
            @PathVariable UUID publicId,
            @Valid @RequestBody ProgramRequest request
    ) {
        ProgramDto updated = programService.updateProgram(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Degree program updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Delete degree program", description = "Soft delete a degree program.")
    public ResponseEntity<ApiResponse<Void>> deleteProgram(@PathVariable UUID publicId) {
        programService.deleteProgram(publicId);
        return ResponseEntity.ok(ApiResponse.message("Program deleted successfully"));
    }
}
