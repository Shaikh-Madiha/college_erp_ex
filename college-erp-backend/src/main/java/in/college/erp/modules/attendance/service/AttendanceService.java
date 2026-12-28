package in.college.erp.modules.attendance.service;

import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.attendance.dto.AttendanceSessionDto;
import in.college.erp.modules.attendance.dto.AttendanceShortageAlertDto;
import in.college.erp.modules.attendance.dto.BulkAttendanceMarkRequest;
import in.college.erp.modules.attendance.dto.CreateAttendanceSessionRequest;
import in.college.erp.modules.attendance.dto.StudentAttendanceHistoryDto;
import in.college.erp.modules.attendance.dto.StudentAttendanceSummaryDto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AttendanceService {

    AttendanceSessionDto createSession(CreateAttendanceSessionRequest request);

    AttendanceSessionDto bulkMarkAttendance(UUID sessionPublicId, BulkAttendanceMarkRequest request);

    AttendanceSessionDto getSessionByPublicId(UUID publicId);

    PagedResponse<AttendanceSessionDto> getSessions(
            Long collegeId,
            Long courseId,
            Long sectionId,
            Long facultyId,
            LocalDate sessionDate,
            int page,
            int size
    );

    List<StudentAttendanceSummaryDto> getStudentAttendanceSummary(UUID studentPublicId);

    List<StudentAttendanceHistoryDto> getStudentAttendanceHistory(UUID studentPublicId);

    List<AttendanceShortageAlertDto> getShortageAlerts(Long courseId, Long sectionId);

    List<AttendanceShortageAlertDto> getShortageAlertsForCollege(Long collegeId, Long courseId, Long sectionId);
}
