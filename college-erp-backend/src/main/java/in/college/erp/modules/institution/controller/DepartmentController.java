package in.college.erp.modules.institution.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.institution.dto.DepartmentDto;
import in.college.erp.modules.institution.dto.DepartmentRequest;
import in.college.erp.modules.institution.service.DepartmentService;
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
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
@Tag(name = "Institution - Department Management", description = "Endpoints for academic and administrative department management.")
@SecurityRequirement(name = "BearerAuth")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final in.college.erp.modules.institution.service.InstitutionIsolationService isolationService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('DEPARTMENT_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List departments for college", description = "Retrieve list of active departments belonging to a college (or all authorized colleges when allColleges=true) with pagination.")
    public ResponseEntity<ApiResponse<PagedResponse<DepartmentDto>>> getDepartments(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false, defaultValue = "false") boolean allColleges,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "name") String sortBy,
            @RequestParam(required = false, defaultValue = "ASC") String sortDirection
    ) {
        if (allColleges && collegeId == null) {
            return ResponseEntity.ok(ApiResponse.ok(departmentService.getDepartmentsForAuthorizedColleges(page, size, sortBy, sortDirection)));
        }
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        PagedResponse<DepartmentDto> departments = departmentService.getDepartmentsByCollege(effectiveCollegeId, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(ApiResponse.ok(departments));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('DEPARTMENT_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get department by public UUID", description = "Retrieve single department details by public UUID.")
    public ResponseEntity<ApiResponse<DepartmentDto>> getDepartment(@PathVariable UUID publicId) {
        DepartmentDto department = departmentService.getDepartmentByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(department));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('DEPARTMENT_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get department by internal ID", description = "Retrieve single department details by internal numeric ID.")
    public ResponseEntity<ApiResponse<DepartmentDto>> getDepartmentById(@PathVariable Long id) {
        DepartmentDto department = departmentService.getDepartmentById(id);
        return ResponseEntity.ok(ApiResponse.ok(department));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN')")
    @Operation(summary = "Create department", description = "Register a new department under an institution.")
    public ResponseEntity<ApiResponse<DepartmentDto>> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        DepartmentDto created = departmentService.createDepartment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Department created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN')")
    @Operation(summary = "Update department", description = "Update department details or HOD assignment.")
    public ResponseEntity<ApiResponse<DepartmentDto>> updateDepartment(
            @PathVariable UUID publicId,
            @Valid @RequestBody DepartmentRequest request
    ) {
        DepartmentDto updated = departmentService.updateDepartment(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Department updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN')")
    @Operation(summary = "Delete department", description = "Soft delete a department.")
    public ResponseEntity<ApiResponse<Void>> deleteDepartment(@PathVariable UUID publicId) {
        departmentService.deleteDepartment(publicId);
        return ResponseEntity.ok(ApiResponse.message("Department deleted successfully"));
    }
}
