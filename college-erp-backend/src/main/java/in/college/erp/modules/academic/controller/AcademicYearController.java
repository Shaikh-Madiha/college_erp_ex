package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.dto.AcademicYearDto;
import in.college.erp.modules.academic.dto.AcademicYearRequest;
import in.college.erp.modules.academic.service.AcademicYearService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/academic-years")
@RequiredArgsConstructor
@Tag(name = "Academic - Academic Calendar", description = "Endpoints for academic calendar and session years.")
@SecurityRequirement(name = "BearerAuth")
public class AcademicYearController {

    private final AcademicYearService academicYearService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAuthority('SEMESTER_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List academic years", description = "Retrieve list of configured academic calendar years.")
    public ResponseEntity<ApiResponse<List<AcademicYearDto>>> getAcademicYears(
            @RequestParam(required = false) Long collegeId
    ) {
        List<AcademicYearDto> list = academicYearService.getAcademicYears(collegeId);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_READ') or hasAuthority('SEMESTER_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get academic year by UUID", description = "Retrieve specific academic year by public UUID.")
    public ResponseEntity<ApiResponse<AcademicYearDto>> getAcademicYear(@PathVariable UUID publicId) {
        AcademicYearDto dto = academicYearService.getAcademicYearByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_WRITE') or hasAuthority('SEMESTER_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create academic year", description = "Configure a new academic calendar session.")
    public ResponseEntity<ApiResponse<AcademicYearDto>> createAcademicYear(@Valid @RequestBody AcademicYearRequest request) {
        AcademicYearDto created = academicYearService.createAcademicYear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Academic year created successfully"));
    }

    @PutMapping("/{publicId}/set-current")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('INSTITUTION_WRITE') or hasAuthority('SEMESTER_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Set current academic year", description = "Activate an academic year as the operational session.")
    public ResponseEntity<ApiResponse<AcademicYearDto>> setCurrentAcademicYear(@PathVariable UUID publicId) {
        AcademicYearDto updated = academicYearService.setCurrentAcademicYear(publicId);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Active academic session updated"));
    }
}
