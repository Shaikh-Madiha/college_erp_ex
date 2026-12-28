package in.college.erp.modules.attendance.controller;

import in.college.erp.common.response.ApiResponse;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.attendance.dto.AttendanceSessionDto;
import in.college.erp.modules.attendance.dto.AttendanceShortageAlertDto;
import in.college.erp.modules.attendance.dto.BulkAttendanceMarkRequest;
import in.college.erp.modules.attendance.dto.CreateAttendanceSessionRequest;
import in.college.erp.modules.attendance.dto.StudentAttendanceHistoryDto;
import in.college.erp.modules.attendance.dto.StudentAttendanceSummaryDto;
import in.college.erp.modules.attendance.service.AttendanceService;
import in.college.erp.modules.student.service.StudentAccessGuard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
@Tag(name = "Attendance Engine & Shortage Tracking", description = "Endpoints for period-wise daily attendance marking, student statistics, and shortage alerts.")
@SecurityRequirement(name = "BearerAuth")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final StudentAccessGuard studentAccessGuard;

    @PostMapping("/sessions")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('ATTENDANCE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN', 'FACULTY')")
    @Operation(summary = "Create attendance session", description = "Create attendance period session for a course section and auto-populate class roster.")
    public ResponseEntity<ApiResponse<AttendanceSessionDto>> createSession(@Valid @RequestBody CreateAttendanceSessionRequest request) {
        AttendanceSessionDto session = attendanceService.createSession(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(session, "Attendance session initialized"));
    }

    @PostMapping("/sessions/{sessionPublicId}/mark")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('ATTENDANCE_WRITE') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN', 'FACULTY')")
    @Operation(summary = "Bulk mark attendance", description = "High-speed 1-click batch marking of student attendance with optimistic concurrency control.")
    public ResponseEntity<ApiResponse<AttendanceSessionDto>> bulkMarkAttendance(
            @PathVariable UUID sessionPublicId,
            @Valid @RequestBody BulkAttendanceMarkRequest request
    ) {
        AttendanceSessionDto marked = attendanceService.bulkMarkAttendance(sessionPublicId, request);
        return ResponseEntity.ok(ApiResponse.ok(marked, "Attendance marked successfully"));
    }

    @GetMapping("/sessions/{sessionPublicId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN', 'FACULTY')")
    @Operation(summary = "Get session details", description = "Retrieve attendance session details and per-student records.")
    public ResponseEntity<ApiResponse<AttendanceSessionDto>> getSession(@PathVariable UUID sessionPublicId) {
        AttendanceSessionDto session = attendanceService.getSessionByPublicId(sessionPublicId);
        return ResponseEntity.ok(ApiResponse.ok(session));
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN', 'FACULTY')")
    @Operation(summary = "List attendance sessions", description = "Retrieve paginated list of attendance sessions filtered by course, section, date, or faculty.")
    public ResponseEntity<ApiResponse<PagedResponse<AttendanceSessionDto>>> getSessions(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sessionDate,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size
    ) {
        PagedResponse<AttendanceSessionDto> paged = attendanceService.getSessions(
                collegeId, courseId, sectionId, facultyId, sessionDate, page, size
        );
        return ResponseEntity.ok(ApiResponse.ok(paged));
    }

    @GetMapping("/students/{studentPublicId}/summary")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('ATTENDANCE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get student attendance summary", description = "Retrieve course-wise attendance breakdown, percentage, and shortage flag for a student.")
    public ResponseEntity<ApiResponse<List<StudentAttendanceSummaryDto>>> getStudentSummary(@PathVariable UUID studentPublicId) {
        studentAccessGuard.assertOwnsStudentPublicId(studentPublicId);
        List<StudentAttendanceSummaryDto> summary = attendanceService.getStudentAttendanceSummary(studentPublicId);
        return ResponseEntity.ok(ApiResponse.ok(summary));
    }

    @GetMapping("/students/{studentPublicId}/history")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('ATTENDANCE_READ') or hasAnyRole('TENANT_ADMIN', 'ADMIN', 'FACULTY', 'STUDENT')")
    @Operation(summary = "Get student attendance history", description = "Retrieve chronological period-wise attendance records for a student.")
    public ResponseEntity<ApiResponse<List<StudentAttendanceHistoryDto>>> getStudentHistory(@PathVariable UUID studentPublicId) {
        studentAccessGuard.assertOwnsStudentPublicId(studentPublicId);
        List<StudentAttendanceHistoryDto> history = attendanceService.getStudentAttendanceHistory(studentPublicId);
        return ResponseEntity.ok(ApiResponse.ok(history));
    }

    @GetMapping("/shortage-alerts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'TENANT_ADMIN', 'ADMIN', 'DEPARTMENT_ADMIN', 'FACULTY')")
    @Operation(summary = "Get attendance shortage warnings", description = "Retrieve list of students below 75% attendance threshold with critical/warning alert level.")
    public ResponseEntity<ApiResponse<List<AttendanceShortageAlertDto>>> getShortageAlerts(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long sectionId
    ) {
        if (collegeId != null) {
            return ResponseEntity.ok(ApiResponse.ok(attendanceService.getShortageAlertsForCollege(collegeId, courseId, sectionId)));
        }
        List<AttendanceShortageAlertDto> alerts = attendanceService.getShortageAlerts(courseId, sectionId);
        return ResponseEntity.ok(ApiResponse.ok(alerts));
    }
}
