package in.college.erp.modules.academic.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.academic.dto.AssignmentDto;
import in.college.erp.modules.academic.dto.AssignmentRequest;
import in.college.erp.modules.academic.dto.AssignmentSubmissionDto;
import in.college.erp.modules.academic.dto.AssignmentSubmissionRequest;
import in.college.erp.modules.academic.dto.GradeSubmissionRequest;
import in.college.erp.modules.academic.service.AssignmentService;
import in.college.erp.modules.student.service.StudentAccessGuard;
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
@RequestMapping("/api/v1/assignments")
@RequiredArgsConstructor
@Tag(name = "Academic - Assignments Lifecycle", description = "Endpoints for creating, publishing, submitting and grading academic assignments.")
@SecurityRequirement(name = "BearerAuth")
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final StudentAccessGuard studentAccessGuard;

    @GetMapping("/faculty/{facultyId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.create') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Get assignments by faculty", description = "List all assignments created by a specific faculty member.")
    public ResponseEntity<ApiResponse<List<AssignmentDto>>> getAssignmentsByFaculty(@PathVariable Long facultyId) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getAssignmentsByFaculty(facultyId)));
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.submit') or hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get assignments for student", description = "List all published assignments for a student's cohort.")
    public ResponseEntity<ApiResponse<List<AssignmentDto>>> getAssignmentsForStudent(@PathVariable Long studentId) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getAssignmentsForStudent(studentId)));
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Get assignments by course", description = "List all assignments for a course.")
    public ResponseEntity<ApiResponse<List<AssignmentDto>>> getAssignmentsByCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getAssignmentsByCourse(courseId)));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Get assignment by UUID", description = "Retrieve assignment details by public UUID.")
    public ResponseEntity<ApiResponse<AssignmentDto>> getAssignmentByPublicId(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getAssignmentByPublicId(publicId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.create') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Create assignment", description = "Draft a new course assignment.")
    public ResponseEntity<ApiResponse<AssignmentDto>> createAssignment(@Valid @RequestBody AssignmentRequest request) {
        AssignmentDto created = assignmentService.createAssignment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Assignment created successfully"));
    }

    @PutMapping("/{publicId}/publish")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.publish') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Publish assignment", description = "Publish a drafted assignment to students.")
    public ResponseEntity<ApiResponse<AssignmentDto>> publishAssignment(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.publishAssignment(publicId), "Assignment published successfully"));
    }

    @PutMapping("/{publicId}/close")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.publish') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Close assignment", description = "Close assignment to reject further submissions.")
    public ResponseEntity<ApiResponse<AssignmentDto>> closeAssignment(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.closeAssignment(publicId), "Assignment closed successfully"));
    }

    @PostMapping("/{publicId}/submissions")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.submit') or hasRole('STUDENT')")
    @Operation(summary = "Submit assignment", description = "Student submits solution or file attachment.")
    public ResponseEntity<ApiResponse<AssignmentSubmissionDto>> submitAssignment(
            @PathVariable UUID publicId,
            @Valid @RequestBody AssignmentSubmissionRequest request
    ) {
        studentAccessGuard.assertOwnsStudentId(request.getStudentId());
        AssignmentSubmissionDto submission = assignmentService.submitAssignment(publicId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(submission, "Assignment submitted successfully"));
    }

    @GetMapping("/{publicId}/submissions")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.evaluate') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Get submissions for assignment", description = "List student submissions for grading.")
    public ResponseEntity<ApiResponse<List<AssignmentSubmissionDto>>> getSubmissionsForAssignment(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getSubmissionsForAssignment(publicId)));
    }

    @PutMapping("/submissions/{submissionPublicId}/grade")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('assignment.evaluate') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Grade submission", description = "Evaluate a student's submission and assign marks/feedback.")
    public ResponseEntity<ApiResponse<AssignmentSubmissionDto>> gradeSubmission(
            @PathVariable UUID submissionPublicId,
            @Valid @RequestBody GradeSubmissionRequest request
    ) {
        AssignmentSubmissionDto graded = assignmentService.gradeSubmission(submissionPublicId, request);
        return ResponseEntity.ok(ApiResponse.ok(graded, "Submission evaluated successfully"));
    }
}
