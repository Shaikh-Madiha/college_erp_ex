package in.college.erp.modules.exam.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.exam.dto.CreateOnlineExamRequest;
import in.college.erp.modules.exam.dto.OnlineExamDto;
import in.college.erp.modules.exam.dto.StudentExamAttemptDto;
import in.college.erp.modules.exam.dto.SubmitExamAnswersRequest;
import in.college.erp.modules.exam.service.OnlineExamService;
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
@RequestMapping("/api/v1/online-exams")
@RequiredArgsConstructor
@Tag(name = "Online Examinations Engine", description = "Endpoints for authoring timed online exams, student test taking, timer engine, and auto-evaluation.")
@SecurityRequirement(name = "BearerAuth")
public class OnlineExamController {

    private final OnlineExamService onlineExamService;
    private final StudentAccessGuard studentAccessGuard;

    @GetMapping("/faculty/{facultyId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('exam.create') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get online exams by faculty", description = "List all online exams created by a faculty member.")
    public ResponseEntity<ApiResponse<List<OnlineExamDto>>> getExamsByFaculty(@PathVariable Long facultyId) {
        return ResponseEntity.ok(ApiResponse.ok(onlineExamService.getExamsByFaculty(facultyId)));
    }

    @GetMapping("/student/{studentId}/available")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('exam.participate') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get available exams for student", description = "List online exams scheduled for student cohort.")
    public ResponseEntity<ApiResponse<List<OnlineExamDto>>> getAvailableExamsForStudent(@PathVariable Long studentId) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(onlineExamService.getAvailableExamsForStudent(studentId)));
    }

    @GetMapping("/{publicId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get exam details by UUID", description = "Retrieve full exam questions and parameters.")
    public ResponseEntity<ApiResponse<OnlineExamDto>> getExamByPublicId(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(onlineExamService.getExamByPublicId(publicId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('exam.create') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Create online exam", description = "Schedule an online timed exam with question roster.")
    public ResponseEntity<ApiResponse<OnlineExamDto>> createOnlineExam(@Valid @RequestBody CreateOnlineExamRequest request) {
        OnlineExamDto created = onlineExamService.createOnlineExam(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Online exam created successfully"));
    }

    @PutMapping("/{publicId}/publish")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('exam.publish') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Publish online exam", description = "Activate exam for student participation.")
    public ResponseEntity<ApiResponse<OnlineExamDto>> publishOnlineExam(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(onlineExamService.publishOnlineExam(publicId), "Online exam published successfully"));
    }

    @PostMapping("/{publicId}/start")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('exam.participate') or hasRole('STUDENT')")
    @Operation(summary = "Start exam attempt", description = "Initiate student test attempt and start timer.")
    public ResponseEntity<ApiResponse<StudentExamAttemptDto>> startExamAttempt(
            @PathVariable UUID publicId,
            @RequestParam Long studentId
    ) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        StudentExamAttemptDto attempt = onlineExamService.startExamAttempt(publicId, studentId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(attempt, "Exam attempt started"));
    }

    @PostMapping("/attempts/{attemptPublicId}/submit")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('exam.participate') or hasRole('STUDENT')")
    @Operation(summary = "Submit exam answers", description = "Submit final answers, finish timer, and auto-score.")
    public ResponseEntity<ApiResponse<StudentExamAttemptDto>> submitExamAnswers(
            @PathVariable UUID attemptPublicId,
            @RequestBody SubmitExamAnswersRequest request
    ) {
        studentAccessGuard.assertOwnsExamAttempt(attemptPublicId);
        StudentExamAttemptDto result = onlineExamService.submitExamAnswers(attemptPublicId, request);
        return ResponseEntity.ok(ApiResponse.ok(result, "Exam answers submitted and evaluated"));
    }

    @GetMapping("/{publicId}/attempts")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('exam.evaluate') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get exam attempts", description = "List all student participation attempts for this exam.")
    public ResponseEntity<ApiResponse<List<StudentExamAttemptDto>>> getAttemptsForExam(@PathVariable UUID publicId) {
        return ResponseEntity.ok(ApiResponse.ok(onlineExamService.getAttemptsForExam(publicId)));
    }

    @GetMapping("/attempts/student/{studentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get student attempts", description = "List all exams taken by student.")
    public ResponseEntity<ApiResponse<List<StudentExamAttemptDto>>> getAttemptsByStudent(@PathVariable Long studentId) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(onlineExamService.getAttemptsByStudent(studentId)));
    }
}
