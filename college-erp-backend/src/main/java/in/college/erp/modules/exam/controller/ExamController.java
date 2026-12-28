package in.college.erp.modules.exam.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.modules.exam.dto.BulkMarksEntryRequest;
import in.college.erp.modules.exam.dto.CourseExamDto;
import in.college.erp.modules.exam.dto.CreateCourseExamRequest;
import in.college.erp.modules.exam.dto.CreateExamTermRequest;
import in.college.erp.modules.exam.dto.ExamStatsDto;
import in.college.erp.modules.exam.dto.ExamTermDto;
import in.college.erp.modules.exam.dto.GradingRuleDto;
import in.college.erp.modules.exam.dto.ModerateMarksRequest;
import in.college.erp.modules.exam.dto.SaveGradingRulesRequest;
import in.college.erp.modules.exam.dto.StudentExamMarkDto;
import in.college.erp.modules.exam.dto.StudentGradeSheetDto;
import in.college.erp.modules.exam.dto.StudentSgpaDto;
import in.college.erp.modules.exam.service.ExamService;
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

@RestController
@RequestMapping("/api/v1/exams")
@RequiredArgsConstructor
@Tag(name = "Examination & SGPA Management", description = "Endpoints for scheduling exams, bulk marks entry, moderation, and automated SGPA/CGPA evaluation.")
@SecurityRequirement(name = "BearerAuth")
public class ExamController {

    private final ExamService examService;
    private final StudentAccessGuard studentAccessGuard;

    @GetMapping("/terms")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Exam Terms", description = "List exam cycles (e.g. Mid-Term, End-Term).")
    public ResponseEntity<ApiResponse<List<ExamTermDto>>> getExamTerms(@RequestParam(required = false) Long collegeId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.getExamTerms(collegeId)));
    }

    @PostMapping("/terms")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Create Exam Term", description = "Create a new exam cycle/term.")
    public ResponseEntity<ApiResponse<ExamTermDto>> createExamTerm(@Valid @RequestBody CreateExamTermRequest request) {
        ExamTermDto term = examService.createExamTerm(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(term, "Exam term created successfully"));
    }

    @GetMapping("/course-exams")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Course Exams", description = "List exams scheduled for courses in an exam term.")
    public ResponseEntity<ApiResponse<List<CourseExamDto>>> getCourseExams(@RequestParam Long examTermId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.getCourseExams(examTermId)));
    }

    @PostMapping("/course-exams")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Create Course Exam", description = "Schedule an exam for a course within an exam term.")
    public ResponseEntity<ApiResponse<CourseExamDto>> createCourseExam(@Valid @RequestBody CreateCourseExamRequest request) {
        CourseExamDto ce = examService.createCourseExam(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(ce, "Course exam created successfully"));
    }

    @GetMapping("/marks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get Marks for Course Exam", description = "Retrieve student marks roster for a course exam.")
    public ResponseEntity<ApiResponse<List<StudentExamMarkDto>>> getMarksByCourseExam(@RequestParam Long courseExamId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.getMarksByCourseExam(courseExamId)));
    }

    @PostMapping("/marks/bulk")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Bulk Record Marks", description = "Save/update marks for students with automatic grade calculation.")
    public ResponseEntity<ApiResponse<List<StudentExamMarkDto>>> recordBulkMarks(@Valid @RequestBody BulkMarksEntryRequest request) {
        List<StudentExamMarkDto> marks = examService.recordBulkMarks(request);
        return ResponseEntity.ok(ApiResponse.ok(marks, "Marks recorded successfully"));
    }

    @PostMapping("/course-exams/{courseExamId}/submit")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_WRITE') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Submit Course Exam Marks", description = "Transition course exam marks from DRAFT to SUBMITTED for moderation.")
    public ResponseEntity<ApiResponse<CourseExamDto>> submitCourseExamMarks(@PathVariable Long courseExamId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.submitCourseExamMarks(courseExamId), "Marks submitted for moderation"));
    }

    @PostMapping("/course-exams/{courseExamId}/moderate")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_WRITE') or hasAnyRole('ADMIN', 'FACULTY')")
    @Operation(summary = "Moderate Course Exam Marks", description = "Apply moderation adjustments and transition exam to MODERATED.")
    public ResponseEntity<ApiResponse<CourseExamDto>> moderateCourseExamMarks(
            @PathVariable Long courseExamId,
            @RequestBody(required = false) ModerateMarksRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(examService.moderateCourseExamMarks(courseExamId, request), "Marks moderated"));
    }

    @PostMapping("/course-exams/{courseExamId}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Approve & Lock Course Exam", description = "Approve and lock course exam marks before publication.")
    public ResponseEntity<ApiResponse<CourseExamDto>> approveCourseExamMarks(@PathVariable Long courseExamId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.approveCourseExamMarks(courseExamId), "Course exam approved and locked"));
    }

    @PostMapping("/course-exams/{courseExamId}/publish")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Publish Course Exam Results", description = "Declare and publish results so students can immediately view marks and SGPA.")
    public ResponseEntity<ApiResponse<CourseExamDto>> publishCourseExamResults(@PathVariable Long courseExamId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.publishCourseExamResults(courseExamId), "Results declared and published"));
    }

    @PostMapping("/course-exams/{courseExamId}/reopen")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Reopen Locked Course Exam", description = "Unlock a course exam back to DRAFT for corrections.")
    public ResponseEntity<ApiResponse<CourseExamDto>> reopenCourseExamMarks(@PathVariable Long courseExamId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.reopenCourseExamMarks(courseExamId), "Course exam reopened to DRAFT"));
    }

    @GetMapping("/grading-rules")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Grading Rules", description = "Retrieve configured grading rules for the institution.")
    public ResponseEntity<ApiResponse<List<GradingRuleDto>>> getGradingRules(@RequestParam(required = false) Long collegeId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.getGradingRules(collegeId)));
    }

    @PutMapping("/grading-rules")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Save Grading Rules", description = "Configure custom percentage-to-grade-point mapping rules for a college.")
    public ResponseEntity<ApiResponse<List<GradingRuleDto>>> saveGradingRules(@Valid @RequestBody SaveGradingRulesRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(examService.saveGradingRules(request), "Grading rules saved"));
    }

    @GetMapping("/schedule/student/{studentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Student Exam Schedule", description = "Retrieve scheduled course exams for the student's current semester.")
    public ResponseEntity<ApiResponse<List<CourseExamDto>>> getStudentExamSchedule(@PathVariable Long studentId) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(examService.getStudentExamSchedule(studentId)));
    }

    @PostMapping("/sgpa/calculate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN')")
    @Operation(summary = "Calculate SGPA Engine", description = "Compute SGPA and CGPA for cohort students based on credits and grade points.")
    public ResponseEntity<ApiResponse<List<StudentSgpaDto>>> calculateCohortSgpa(
            @RequestParam Long programId,
            @RequestParam Long academicYearId,
            @RequestParam Integer semesterNumber
    ) {
        List<StudentSgpaDto> results = examService.calculateCohortSgpa(programId, academicYearId, semesterNumber);
        return ResponseEntity.ok(ApiResponse.ok(results, "SGPA computation completed for cohort"));
    }

    @GetMapping("/gradesheet/student/{studentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('EXAM_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get Student Grade Sheet", description = "Retrieve full semester grade sheet with credit points and SGPA.")
    public ResponseEntity<ApiResponse<StudentGradeSheetDto>> getStudentGradeSheet(
            @PathVariable Long studentId,
            @RequestParam(required = false) Integer semesterNumber
    ) {
        studentAccessGuard.assertOwnsStudentId(studentId);
        return ResponseEntity.ok(ApiResponse.ok(examService.getStudentGradeSheet(studentId, semesterNumber)));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'FACULTY')")
    @Operation(summary = "Get Examination Statistics", description = "Aggregate pass percentages, average SGPA, and exam counts.")
    public ResponseEntity<ApiResponse<ExamStatsDto>> getExamStats(@RequestParam(required = false) Long collegeId) {
        return ResponseEntity.ok(ApiResponse.ok(examService.getExamStats(collegeId)));
    }
}
