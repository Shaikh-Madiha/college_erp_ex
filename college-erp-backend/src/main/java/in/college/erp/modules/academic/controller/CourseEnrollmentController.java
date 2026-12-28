package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.dto.BulkCohortEnrollmentRequest;
import in.college.erp.modules.academic.dto.CourseEnrollmentDto;
import in.college.erp.modules.academic.dto.CourseEnrollmentRequest;
import in.college.erp.modules.academic.service.CourseEnrollmentService;
import in.college.erp.modules.student.service.StudentAccessGuard;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/enrollments")
@RequiredArgsConstructor
@Tag(name = "Academic - Course Enrollments", description = "Endpoints for student course enrollments and bulk cohort enrollment.")
@SecurityRequirement(name = "BearerAuth")
public class CourseEnrollmentController {

    private final CourseEnrollmentService enrollmentService;
    private final StudentAccessGuard studentAccessGuard;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "List college enrollments", description = "List active course enrollments for a college.")
    public ResponseEntity<ApiResponse<List<CourseEnrollmentDto>>> getCollegeEnrollments(
            @RequestParam(required = false) Long collegeId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getEnrollmentsByCollege(collegeId)));
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get student enrollments", description = "List all enrolled courses for a student.")
    public ResponseEntity<ApiResponse<List<CourseEnrollmentDto>>> getStudentEnrollments(@PathVariable Long studentId) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getEnrollmentsByStudent(studentId)));
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get course enrollments", description = "List all students enrolled in a course.")
    public ResponseEntity<ApiResponse<List<CourseEnrollmentDto>>> getCourseEnrollments(@PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getEnrollmentsByCourse(courseId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Enroll student in course", description = "Enroll an individual student into a course.")
    public ResponseEntity<ApiResponse<CourseEnrollmentDto>> enrollStudent(@Valid @RequestBody CourseEnrollmentRequest request) {
        studentAccessGuard.assertOwnsStudentId(request.getStudentId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(enrollmentService.enrollStudent(request), "Student enrolled in course"));
    }

    @PostMapping("/bulk-cohort")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Bulk enroll cohort", description = "Enroll all students in a section or program/semester into a course.")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> bulkEnrollCohort(
            @Valid @RequestBody BulkCohortEnrollmentRequest request
    ) {
        int enrolledCount = enrollmentService.bulkEnrollCohort(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(Map.of("enrolledCount", enrolledCount), "Cohort enrolled successfully"));
    }

    @DeleteMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Drop enrollment", description = "Drop a student from a course enrollment.")
    public ResponseEntity<ApiResponse<Void>> dropEnrollment(@PathVariable UUID publicId) {
        enrollmentService.dropEnrollment(publicId);
        return ResponseEntity.ok(ApiResponse.message("Enrollment removed"));
    }
}
