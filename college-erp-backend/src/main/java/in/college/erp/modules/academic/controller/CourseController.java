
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

/**
 * Legacy/alias REST controller for Degree Program Master Data.
 * Routes to {@link ProgramService} (canonical endpoint: {@code /api/v1/programs}).
 * For subject-level courses, syllabus, and faculty allocations, use {@code /api/v1/academic/subjects}.
 */
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
@Tag(name = "Academic - Courses & Programs (Legacy Alias)", description = "Alias for /api/v1/programs (degree programs). For subject catalog & faculty allocations, use /api/v1/academic/subjects.")
@SecurityRequirement(name = "BearerAuth")
public class CourseController {

    private final ProgramService programService;
    private final in.college.erp.modules.institution.service.InstitutionIsolationService isolationService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAuthority('COURSE_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List courses/programs", description = "Retrieve paginated course and degree programs filtered by department or college.")
    public ResponseEntity<ApiResponse<PagedResponse<ProgramDto>>> getCourses(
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
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAuthority('COURSE_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get course by UUID", description = "Retrieve specific course/program details by public UUID.")
    public ResponseEntity<ApiResponse<ProgramDto>> getCourse(@PathVariable UUID publicId) {
        ProgramDto dto = programService.getProgramByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_READ') or hasAuthority('COURSE_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get course by internal ID", description = "Retrieve specific course/program details by internal numeric ID.")
    public ResponseEntity<ApiResponse<ProgramDto>> getCourseById(@PathVariable Long id) {
        ProgramDto dto = programService.getProgramById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasAuthority('COURSE_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create course", description = "Register a new course/program under an academic department.")
    public ResponseEntity<ApiResponse<ProgramDto>> createCourse(@Valid @RequestBody ProgramRequest request) {
        ProgramDto created = programService.createProgram(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Course created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasAuthority('COURSE_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Update course", description = "Update course/program details.")
    public ResponseEntity<ApiResponse<ProgramDto>> updateCourse(
            @PathVariable UUID publicId,
            @Valid @RequestBody ProgramRequest request
    ) {
        ProgramDto updated = programService.updateProgram(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Course updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('TENANT_ADMIN') or hasAuthority('PROGRAM_WRITE') or hasAuthority('COURSE_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Delete course", description = "Soft delete a course/program.")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(@PathVariable UUID publicId) {
        programService.deleteProgram(publicId);
        return ResponseEntity.ok(ApiResponse.message("Course deleted successfully"));
    }
}
