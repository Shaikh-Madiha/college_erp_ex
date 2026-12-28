package in.college.erp.modules.faculty.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.faculty.dto.FacultyDto;
import in.college.erp.modules.faculty.dto.FacultyRequest;
import in.college.erp.modules.faculty.service.FacultyService;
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
@RequestMapping("/api/v1/faculty")
@RequiredArgsConstructor
@Tag(name = "Faculty Management", description = "Endpoints for managing institutional teaching staff and academic personnel.")
@SecurityRequirement(name = "BearerAuth")
public class FacultyController {

    private final FacultyService facultyService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List and search faculty", description = "Retrieve paginated faculty directory with search and departmental filtering.")
    public ResponseEntity<ApiResponse<PagedResponse<FacultyDto>>> getFaculty(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String designation,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "firstName") String sortBy,
            @RequestParam(required = false, defaultValue = "ASC") String sortDirection
    ) {
        PagedResponse<FacultyDto> paged = facultyService.getFaculty(
                collegeId, departmentId, designation, status, search, page, size, sortBy, sortDirection
        );
        return ResponseEntity.ok(ApiResponse.ok(paged));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get faculty by UUID", description = "Retrieve faculty profile by public UUID.")
    public ResponseEntity<ApiResponse<FacultyDto>> getFacultyByPublicId(@PathVariable UUID publicId) {
        FacultyDto dto = facultyService.getFacultyByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get faculty by Employee ID", description = "Retrieve faculty member by institution employee identifier.")
    public ResponseEntity<ApiResponse<FacultyDto>> getFacultyByEmployeeId(@PathVariable String employeeId) {
        FacultyDto dto = facultyService.getFacultyByEmployeeId(employeeId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/department/{departmentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get faculty by department", description = "Retrieve full list of faculty assigned to a specific department.")
    public ResponseEntity<ApiResponse<List<FacultyDto>>> getFacultyByDepartment(@PathVariable Long departmentId) {
        List<FacultyDto> list = facultyService.getFacultyByDepartment(departmentId);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN')")
    @Operation(summary = "Register new faculty", description = "Add a new faculty member with automated employee ID generation.")
    public ResponseEntity<ApiResponse<FacultyDto>> createFaculty(@Valid @RequestBody FacultyRequest request) {
        FacultyDto created = facultyService.createFaculty(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Faculty registered successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN')")
    @Operation(summary = "Update faculty profile", description = "Update faculty details, designation, or department.")
    public ResponseEntity<ApiResponse<FacultyDto>> updateFaculty(
            @PathVariable UUID publicId,
            @Valid @RequestBody FacultyRequest request
    ) {
        FacultyDto updated = facultyService.updateFaculty(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Faculty updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN')")
    @Operation(summary = "Soft delete faculty", description = "Mark faculty record as deleted.")
    public ResponseEntity<ApiResponse<Void>> deleteFaculty(@PathVariable UUID publicId) {
        facultyService.deleteFaculty(publicId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Faculty deleted successfully"));
    }
}
