package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.AllocationDto;
import in.college.erp.modules.academic.dto.AllocationRequest;
import in.college.erp.modules.academic.dto.CourseDto;
import in.college.erp.modules.academic.dto.CourseRequest;
import in.college.erp.modules.academic.service.CourseService;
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
@RequestMapping("/api/v1/academic/subjects")
@RequiredArgsConstructor
@Tag(name = "Academic - Subjects & Course Catalog", description = "Endpoints for academic courses/subjects, syllabus, and faculty allocations.")
@SecurityRequirement(name = "BearerAuth")
public class CourseSubjectController {

    private final CourseService courseService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('COURSE_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "List and search courses/subjects", description = "Retrieve paginated course catalog filtered by department, program, semester.")
    public ResponseEntity<ApiResponse<PagedResponse<CourseDto>>> getCourses(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Integer semesterNumber,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "name") String sortBy,
            @RequestParam(required = false, defaultValue = "ASC") String sortDirection
    ) {
        PagedResponse<CourseDto> paged = courseService.getCourses(
                collegeId, departmentId, programId, semesterNumber, search, page, size, sortBy, sortDirection
        );
        return ResponseEntity.ok(ApiResponse.ok(paged));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('COURSE_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get course by UUID", description = "Retrieve course syllabus and metadata by public UUID.")
    public ResponseEntity<ApiResponse<CourseDto>> getCourseByPublicId(@PathVariable UUID publicId) {
        CourseDto dto = courseService.getCourseByPublicId(publicId);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/id/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('COURSE_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get course by ID", description = "Retrieve course by internal numeric ID.")
    public ResponseEntity<ApiResponse<CourseDto>> getCourseById(@PathVariable Long id) {
        CourseDto dto = courseService.getCourseById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/department/{departmentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('COURSE_READ') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get courses by department", description = "Retrieve all courses under a specific department.")
    public ResponseEntity<ApiResponse<List<CourseDto>>> getCoursesByDepartment(@PathVariable Long departmentId) {
        List<CourseDto> list = courseService.getCoursesByDepartment(departmentId);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('COURSE_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Create course", description = "Register a new academic course/subject.")
    public ResponseEntity<ApiResponse<CourseDto>> createCourse(@Valid @RequestBody CourseRequest request) {
        CourseDto created = courseService.createCourse(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Course created successfully"));
    }

    @PutMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('COURSE_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Update course", description = "Update course syllabus and parameters.")
    public ResponseEntity<ApiResponse<CourseDto>> updateCourse(
            @PathVariable UUID publicId,
            @Valid @RequestBody CourseRequest request
    ) {
        CourseDto updated = courseService.updateCourse(publicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Course updated successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('COURSE_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Soft delete course", description = "Mark course as deleted.")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(@PathVariable UUID publicId) {
        courseService.deleteCourse(publicId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Course deleted successfully"));
    }

    @PostMapping("/allocations")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Allocate faculty to course", description = "Assign faculty to teach a course for a specific section and academic year.")
    public ResponseEntity<ApiResponse<AllocationDto>> allocateFaculty(@Valid @RequestBody AllocationRequest request) {
        AllocationDto allocation = courseService.allocateFaculty(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(allocation, "Faculty allocated successfully"));
    }

    @GetMapping("/allocations")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get college allocations", description = "List all faculty-course allocations for a college.")
    public ResponseEntity<ApiResponse<List<AllocationDto>>> getAllocationsByCollege(@RequestParam(required = false) Long collegeId) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.getAllocationsByCollege(collegeId)));
    }

    @GetMapping("/allocations/faculty/{facultyId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get faculty allocations", description = "List all courses allocated to a specific faculty member.")
    public ResponseEntity<ApiResponse<List<AllocationDto>>> getAllocationsByFaculty(@PathVariable Long facultyId) {
        List<AllocationDto> list = courseService.getAllocationsByFaculty(facultyId);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/allocations/course/{courseId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get course allocations", description = "List all faculty assignments for a specific course.")
    public ResponseEntity<ApiResponse<List<AllocationDto>>> getAllocationsByCourse(@PathVariable Long courseId) {
        List<AllocationDto> list = courseService.getAllocationsByCourse(courseId);
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @DeleteMapping("/allocations/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('FACULTY_WRITE') or hasRole('ADMIN')")
    @Operation(summary = "Remove faculty allocation", description = "Unassign faculty from course allocation.")
    public ResponseEntity<ApiResponse<Void>> removeAllocation(@PathVariable UUID publicId) {
        courseService.removeAllocation(publicId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Allocation removed successfully"));
    }
}
