package in.college.erp.modules.attendance.service;

import in.college.erp.modules.attendance.dto.AttendanceShortageAlertDto;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.notice.entity.Notice;
import in.college.erp.modules.notice.repository.NoticeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class AttendanceShortageScheduler {

    private final AttendanceService attendanceService;
    private final CollegeRepository collegeRepository;
    private final NoticeRepository noticeRepository;

    /**
     * Evaluates student attendance shortages daily and publishes an institutional
     * summary notice when students drop below the 75% statutory threshold.
     */
    @Scheduled(cron = "${erp.attendance.shortage-cron:0 0 6 * * *}")
    @Transactional
    public void evaluateDailyAttendanceShortages() {
        List<College> colleges = collegeRepository.findAllByIsDeletedFalse();
        String todayTitle = "Attendance Shortage Advisory (" + LocalDate.now() + ")";
        Instant startOfDay = Instant.now().truncatedTo(ChronoUnit.DAYS);

        for (College college : colleges) {
            List<AttendanceShortageAlertDto> alerts =
                    attendanceService.getShortageAlertsForCollege(college.getId(), null, null);
            if (alerts.isEmpty()) {
                log.debug("Daily attendance shortage check for college {} completed: 0 alerts.", college.getCode());
                continue;
            }

            Map<Long, List<AttendanceShortageAlertDto>> byCourse = alerts.stream()
                    .collect(Collectors.groupingBy(AttendanceShortageAlertDto::getCourseId));
            log.warn("Daily attendance shortage sweep for college {} detected {} alerts across {} courses.",
                    college.getCode(), alerts.size(), byCourse.size());

            boolean alreadyNotifiedToday = noticeRepository
                    .existsByCollegeIdAndTitleAndPublishedAtAfterAndIsDeletedFalse(
                            college.getId(), todayTitle, startOfDay);
            if (!alreadyNotifiedToday) {
                Notice advisory = Notice.builder()
                        .college(college)
                        .title(todayTitle)
                        .content("Automated Attendance Monitor: " + alerts.size()
                                + " course attendance shortage alert(s) below the 75% minimum threshold were flagged today. "
                                + "Affected students should review their attendance dashboard immediately.")
                        .category("ATTENDANCE")
                        .targetRole("ALL")
                        .isPinned(false)
                        .publishedAt(Instant.now())
                        .build();
                advisory.setTenantId(college.getTenantId());
                noticeRepository.save(advisory);
            }
        }
    }
}
