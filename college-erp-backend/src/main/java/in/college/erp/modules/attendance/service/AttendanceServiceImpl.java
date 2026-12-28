package in.college.erp.modules.attendance.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.attendance.dto.AttendanceRecordDto;
import in.college.erp.modules.attendance.dto.AttendanceSessionDto;
import in.college.erp.modules.attendance.dto.AttendanceShortageAlertDto;
import in.college.erp.modules.attendance.dto.BulkAttendanceMarkRequest;
import in.college.erp.modules.attendance.dto.CreateAttendanceSessionRequest;
import in.college.erp.modules.attendance.dto.MarkAttendanceItem;
import in.college.erp.modules.attendance.dto.StudentAttendanceHistoryDto;
import in.college.erp.modules.attendance.dto.StudentAttendanceSummaryDto;
import in.college.erp.modules.attendance.entity.AttendanceRecord;
import in.college.erp.modules.attendance.entity.AttendanceSession;
import in.college.erp.modules.attendance.repository.AttendanceRecordRepository;
import in.college.erp.modules.attendance.repository.AttendanceSessionRepository;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Room;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.RoomRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final CollegeRepository collegeRepository;
    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final FacultyRepository facultyRepository;
    private final RoomRepository roomRepository;
    private final StudentRepository studentRepository;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional
    public AttendanceSessionDto createSession(CreateAttendanceSessionRequest request) {
        Long collegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        College college = collegeRepository.findById(collegeId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("College not found with ID: " + collegeId));

        Course course = courseRepository.findByIdAndIsDeletedFalse(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with ID: " + request.getCourseId()));
        if (!collegeId.equals(course.getDepartment().getCollege().getId())) {
            throw new IllegalArgumentException("Course does not belong to the selected institution");
        }
        isolationService.validateCurrentUserAccessToDepartment(course.getDepartment().getId());

        Section section = sectionRepository.findById(request.getSectionId())
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Section not found with ID: " + request.getSectionId()));
        if (!collegeId.equals(section.getSemester().getProgram().getDepartment().getCollege().getId())) {
            throw new IllegalArgumentException("Section does not belong to the selected institution");
        }

        Faculty faculty = facultyRepository.findByIdAndIsDeletedFalse(request.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with ID: " + request.getFacultyId()));
        if (!collegeId.equals(faculty.getCollege().getId())) {
            throw new IllegalArgumentException("Faculty member does not belong to the selected institution");
        }
        isolationService.assertFacultyAssignedToCourseSection(course.getId(), section.getId());
        User caller = isolationService.getCurrentUser();
        if (caller != null && isolationService.isFacultyOnly(caller)) {
            Faculty ownFaculty = isolationService.getCurrentFacultyEntity();
            if (ownFaculty == null || !ownFaculty.getId().equals(faculty.getId())) {
                throw new org.springframework.security.access.AccessDeniedException("Faculty can only create attendance sessions for themselves");
            }
        }

        Room room = null;
        if (request.getRoomId() != null) {
            room = roomRepository.findById(request.getRoomId())
                    .filter(r -> !r.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Room not found with ID: " + request.getRoomId()));
            if (!collegeId.equals(room.getCollege().getId())) {
                throw new IllegalArgumentException("Room does not belong to the selected institution");
            }
        }

        boolean sessionExists = sessionRepository.existsByCourseIdAndSectionIdAndSessionDateAndPeriodNumberAndIsDeletedFalse(
                course.getId(), section.getId(), request.getSessionDate(), request.getPeriodNumber()
        );
        if (sessionExists) {
            throw new IllegalArgumentException(String.format(
                    "An attendance session already exists for Course %s, Section %s on %s for Period %d",
                    course.getCode(), section.getName(), request.getSessionDate(), request.getPeriodNumber()
            ));
        }

        AttendanceSession session = AttendanceSession.builder()
                .college(college)
                .course(course)
                .section(section)
                .faculty(faculty)
                .room(room)
                .sessionDate(request.getSessionDate())
                .periodNumber(request.getPeriodNumber())
                .status("SCHEDULED")
                .topic(request.getTopic())
                .build();
        session.setTenantId(college.getTenantId());

        AttendanceSession savedSession = sessionRepository.save(session);

        // Pre-populate attendance records for all active students in section
        List<Student> students = studentRepository.findBySectionIdAndIsDeletedFalse(section.getId());
        List<AttendanceRecord> records = new ArrayList<>();
        for (Student student : students) {
            AttendanceRecord rec = AttendanceRecord.builder()
                    .session(savedSession)
                    .student(student)
                    .status("ABSENT")
                    .remarks("")
                    .version(0L)
                    .build();
            rec.setTenantId(college.getTenantId());
            records.add(rec);
        }
        recordRepository.saveAll(records);
        savedSession.setRecords(records);

        log.info("Created attendance session id: {} for {} students", savedSession.getId(), records.size());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ATTENDANCE")
                .action("CREATED")
                .entityId(savedSession.getId())
                .entityPublicId(savedSession.getPublicId())
                .tenantId(college.getTenantId())
                .collegeId(college.getId())
                .departmentId(course.getDepartment().getId())
                .courseId(course.getId())
                .sectionId(section.getId())
                .facultyUserId(faculty.getUser() != null ? faculty.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Attendance session created: " + course.getCode() + " / " + section.getName())
                .build());
        return mapToDto(savedSession);
    }

    @Override
    @Transactional
    public AttendanceSessionDto bulkMarkAttendance(UUID sessionPublicId, BulkAttendanceMarkRequest request) {
        AttendanceSession session = sessionRepository.findByPublicId(sessionPublicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found with UUID: " + sessionPublicId));
        isolationService.validateCurrentUserAccessToCollege(session.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(session.getCourse().getDepartment().getId());
        isolationService.assertFacultyAssignedToCourseSection(session.getCourse().getId(), session.getSection().getId());

        List<AttendanceRecord> existingRecords = recordRepository.findBySessionIdAndIsDeletedFalse(session.getId());
        Map<Long, AttendanceRecord> recordByStudentId = existingRecords.stream()
                .collect(Collectors.toMap(r -> r.getStudent().getId(), r -> r));

        for (MarkAttendanceItem item : request.getRecords()) {
            AttendanceRecord record = recordByStudentId.get(item.getStudentId());
            if (record != null) {
                if (item.getVersion() != null && !Objects.equals(item.getVersion(), record.getVersion())) {
                    throw new ObjectOptimisticLockingFailureException(AttendanceRecord.class, record.getId());
                }
                record.setStatus(item.getStatus().toUpperCase());
                if (item.getRemarks() != null) {
                    record.setRemarks(item.getRemarks());
                }
            } else {
                Student student = studentRepository.findByIdAndIsDeletedFalse(item.getStudentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + item.getStudentId()));
                if (!session.getCollege().getId().equals(student.getCollege().getId())) {
                    throw new IllegalArgumentException("Student does not belong to this attendance session's institution");
                }
                AttendanceRecord newRec = AttendanceRecord.builder()
                        .session(session)
                        .student(student)
                        .status(item.getStatus().toUpperCase())
                        .remarks(item.getRemarks())
                        .version(0L)
                        .build();
                newRec.setTenantId(session.getTenantId());
                existingRecords.add(newRec);
            }
        }

        recordRepository.saveAll(existingRecords);
        session.setStatus("COMPLETED");
        sessionRepository.save(session);
        session.setRecords(existingRecords);

        log.info("Bulk attendance marked for session UUID: {}, total records: {}", sessionPublicId, existingRecords.size());
        Long deptId = session.getCourse().getDepartment().getId();
        Long facUserId = session.getFaculty().getUser() != null ? session.getFaculty().getUser().getId() : null;
        String actor = isolationService.getCurrentUsername();
        for (AttendanceRecord rec : existingRecords) {
            realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                    .entityType("ATTENDANCE")
                    .action("UPDATED")
                    .entityId(session.getId())
                    .entityPublicId(session.getPublicId())
                    .tenantId(session.getTenantId())
                    .collegeId(session.getCollege().getId())
                    .departmentId(deptId)
                    .courseId(session.getCourse().getId())
                    .sectionId(session.getSection().getId())
                    .studentUserId(rec.getStudent().getUser() != null ? rec.getStudent().getUser().getId() : null)
                    .facultyUserId(facUserId)
                    .actorUsername(actor)
                    .summary("Attendance updated: " + session.getCourse().getCode() + " (" + rec.getStatus() + ")")
                    .build());
        }
        return mapToDto(session);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSessionDto getSessionByPublicId(UUID publicId) {
        AttendanceSession session = sessionRepository.findByPublicId(publicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(session.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(session.getCourse().getDepartment().getId());
        isolationService.assertFacultyAssignedToCourseSection(session.getCourse().getId(), session.getSection().getId());
        List<AttendanceRecord> records = recordRepository.findBySessionIdAndIsDeletedFalse(session.getId());
        session.setRecords(records);
        return mapToDto(session);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AttendanceSessionDto> getSessions(
            Long collegeId,
            Long courseId,
            Long sectionId,
            Long facultyId,
            LocalDate sessionDate,
            int page,
            int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        Pageable pageable = PageRequest.of(page, size);
        User currentUser = isolationService.getCurrentUser();
        Long effectiveFacultyId = facultyId;
        if (currentUser != null && isolationService.isFacultyOnly(currentUser)) {
            Faculty ownFaculty = isolationService.getCurrentFacultyEntity();
            if (ownFaculty == null) {
                return PagedResponse.of(Page.empty(pageable), this::mapToDtoWithoutRecords);
            }
            if (facultyId != null && !facultyId.equals(ownFaculty.getId())) {
                throw new org.springframework.security.access.AccessDeniedException("Faculty can only view their own attendance sessions");
            }
            effectiveFacultyId = ownFaculty.getId();
        }
        Page<AttendanceSession> sessionPage = sessionRepository.searchSessions(
                effectiveCollegeId, courseId, sectionId, effectiveFacultyId, sessionDate, pageable
        );
        if (currentUser != null && isolationService.isDepartmentScopedOnly(currentUser)) {
            Long deptId = isolationService.resolveEffectiveDepartmentId(null);
            List<AttendanceSessionDto> filtered = sessionPage.getContent().stream()
                    .filter(s -> s.getCourse() != null && s.getCourse().getDepartment() != null
                            && deptId.equals(s.getCourse().getDepartment().getId()))
                    .map(this::mapToDtoWithoutRecords)
                    .toList();
            return PagedResponse.<AttendanceSessionDto>builder()
                    .content(filtered)
                    .pageNumber(sessionPage.getNumber())
                    .pageSize(sessionPage.getSize())
                    .totalElements(filtered.size())
                    .totalPages(filtered.isEmpty() ? 0 : 1)
                    .isLast(true)
                    .isFirst(true)
                    .build();
        }

        return PagedResponse.of(sessionPage, this::mapToDtoWithoutRecords);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentAttendanceSummaryDto> getStudentAttendanceSummary(UUID studentPublicId) {
        Student student = studentRepository.findByPublicId(studentPublicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + studentPublicId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(student.getDepartment() != null ? student.getDepartment().getId() : null);
        isolationService.assertFacultyCanAccessStudent(student);

        List<Object[]> stats = recordRepository.getCourseWiseAttendanceStatsForStudent(student.getId());
        List<StudentAttendanceSummaryDto> result = new ArrayList<>();

        String studentName = student.getFirstName() + (student.getLastName() != null ? " " + student.getLastName() : "");

        for (Object[] row : stats) {
            Long courseId = (Long) row[0];
            long total = ((Number) row[1]).longValue();
            long attended = ((Number) row[2]).longValue();
            double pct = total > 0 ? (attended * 100.0) / total : 0.0;
            pct = Math.round(pct * 10.0) / 10.0;

            Course course = courseRepository.findByIdAndIsDeletedFalse(courseId).orElse(null);
            String courseCode = course != null ? course.getCode() : "UNKNOWN";
            String courseName = course != null ? course.getName() : "Unknown Course";

            result.add(StudentAttendanceSummaryDto.builder()
                    .studentId(student.getId())
                    .studentPublicId(student.getPublicId())
                    .enrolmentNo(student.getEnrolmentNo())
                    .studentName(studentName)
                    .courseId(courseId)
                    .courseCode(courseCode)
                    .courseName(courseName)
                    .totalSessions(total)
                    .attendedSessions(attended)
                    .percentage(pct)
                    .isShortage(pct < 75.0)
                    .build());
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentAttendanceHistoryDto> getStudentAttendanceHistory(UUID studentPublicId) {
        Student student = studentRepository.findByPublicId(studentPublicId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with UUID: " + studentPublicId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(student.getDepartment() != null ? student.getDepartment().getId() : null);
        isolationService.assertFacultyCanAccessStudent(student);

        return recordRepository.findHistoryByStudentId(student.getId()).stream()
                .map(r -> {
                    AttendanceSession s = r.getSession();
                    String fName = s.getFaculty() != null
                            ? (s.getFaculty().getFirstName() + (s.getFaculty().getLastName() != null ? " " + s.getFaculty().getLastName() : "")).trim()
                            : "Faculty";
                    return StudentAttendanceHistoryDto.builder()
                            .id(r.getId())
                            .sessionPublicId(s.getPublicId())
                            .sessionDate(s.getSessionDate())
                            .periodNumber(s.getPeriodNumber())
                            .courseId(s.getCourse().getId())
                            .courseCode(s.getCourse().getCode())
                            .courseName(s.getCourse().getName())
                            .sectionName(s.getSection() != null ? s.getSection().getName() : null)
                            .facultyName(fName)
                            .topic(s.getTopic())
                            .status(r.getStatus())
                            .remarks(r.getRemarks())
                            .markedAt(r.getUpdatedAt() != null ? r.getUpdatedAt() : r.getCreatedAt())
                            .build();
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceShortageAlertDto> getShortageAlerts(Long courseId, Long sectionId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(null);
        return getShortageAlertsForCollege(effectiveCollegeId, courseId, sectionId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceShortageAlertDto> getShortageAlertsForCollege(Long collegeId, Long courseId, Long sectionId) {
        if (collegeId != null) {
            isolationService.validateCurrentUserAccessToCollege(collegeId);
        }
        if (courseId != null) {
            Course course = courseRepository.findByIdAndIsDeletedFalse(courseId)
                    .orElseThrow(() -> new ResourceNotFoundException("Course not found with ID: " + courseId));
            Long courseCollegeId = course.getDepartment().getCollege().getId();
            isolationService.validateCurrentUserAccessToCollege(courseCollegeId);
            if (collegeId != null && !collegeId.equals(courseCollegeId)) {
                throw new IllegalArgumentException("Course does not belong to the requested college");
            }
        }
        if (sectionId != null) {
            Section section = sectionRepository.findById(sectionId)
                    .filter(s -> !s.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Section not found with ID: " + sectionId));
            Long sectionCollegeId = section.getSemester().getProgram().getDepartment().getCollege().getId();
            isolationService.validateCurrentUserAccessToCollege(sectionCollegeId);
            if (collegeId != null && !collegeId.equals(sectionCollegeId)) {
                throw new IllegalArgumentException("Section does not belong to the requested college");
            }
        }

        List<Object[]> aggregated = recordRepository.getAggregateAttendanceGrouped(collegeId, courseId, sectionId);
        List<AttendanceShortageAlertDto> alerts = new ArrayList<>();

        for (Object[] row : aggregated) {
            Long studentId = (Long) row[0];
            Long cId = (Long) row[1];
            long total = ((Number) row[2]).longValue();
            long attended = ((Number) row[3]).longValue();

            if (total >= 1) { // evaluate percentage
                double pct = (attended * 100.0) / total;
                pct = Math.round(pct * 10.0) / 10.0;
                if (pct < 75.0) {
                    Student student = studentRepository.findByIdAndIsDeletedFalse(studentId).orElse(null);
                    Course course = courseRepository.findByIdAndIsDeletedFalse(cId).orElse(null);
                    if (student != null && course != null) {
                        String studentName = student.getFirstName() + (student.getLastName() != null ? " " + student.getLastName() : "");
                        String level = pct < 65.0 ? "CRITICAL" : "WARNING";

                        alerts.add(AttendanceShortageAlertDto.builder()
                                .studentId(student.getId())
                                .studentPublicId(student.getPublicId())
                                .enrolmentNo(student.getEnrolmentNo())
                                .studentName(studentName)
                                .studentEmail(student.getEmail())
                                .studentPhone(student.getPhoneNumber())
                                .guardianPhone(student.getGuardianPhone())
                                .courseId(course.getId())
                                .courseCode(course.getCode())
                                .courseName(course.getName())
                                .totalSessions(total)
                                .attendedSessions(attended)
                                .attendancePercentage(pct)
                                .alertLevel(level)
                                .build());
                    }
                }
            }
        }

        return alerts;
    }

    private AttendanceSessionDto mapToDto(AttendanceSession session) {
        List<AttendanceRecord> records = session.getRecords() != null ? session.getRecords() : List.of();
        int total = records.size();
        int present = (int) records.stream().filter(r -> "PRESENT".equalsIgnoreCase(r.getStatus()) || "ON_DUTY".equalsIgnoreCase(r.getStatus())).count();
        int absent = total - present;
        double pct = total > 0 ? (present * 100.0) / total : 0.0;
        pct = Math.round(pct * 10.0) / 10.0;

        List<AttendanceRecordDto> recordDtos = records.stream()
                .map(r -> {
                    String sName = r.getStudent().getFirstName() + (r.getStudent().getLastName() != null ? " " + r.getStudent().getLastName() : "");
                    return AttendanceRecordDto.builder()
                            .id(r.getId())
                            .publicId(r.getPublicId())
                            .sessionId(session.getId())
                            .studentId(r.getStudent().getId())
                            .studentPublicId(r.getStudent().getPublicId())
                            .studentEnrolmentNo(r.getStudent().getEnrolmentNo())
                            .studentRollNumber(r.getStudent().getRollNumber())
                            .studentName(sName)
                            .status(r.getStatus())
                            .remarks(r.getRemarks())
                            .version(r.getVersion())
                            .createdAt(r.getCreatedAt())
                            .build();
                })
                .toList();

        String facultyName = session.getFaculty().getFirstName() + (session.getFaculty().getLastName() != null ? " " + session.getFaculty().getLastName() : "");

        return AttendanceSessionDto.builder()
                .id(session.getId())
                .publicId(session.getPublicId())
                .collegeId(session.getCollege().getId())
                .courseId(session.getCourse().getId())
                .courseCode(session.getCourse().getCode())
                .courseName(session.getCourse().getName())
                .sectionId(session.getSection().getId())
                .sectionName(session.getSection().getName())
                .facultyId(session.getFaculty().getId())
                .facultyName(facultyName)
                .roomId(session.getRoom() != null ? session.getRoom().getId() : null)
                .roomNumber(session.getRoom() != null ? session.getRoom().getRoomNumber() : null)
                .sessionDate(session.getSessionDate())
                .periodNumber(session.getPeriodNumber())
                .status(session.getStatus())
                .topic(session.getTopic())
                .totalStudents(total)
                .presentStudents(present)
                .absentStudents(absent)
                .attendancePercentage(pct)
                .records(recordDtos)
                .createdAt(session.getCreatedAt())
                .build();
    }

    private AttendanceSessionDto mapToDtoWithoutRecords(AttendanceSession session) {
        String facultyName = session.getFaculty().getFirstName() + (session.getFaculty().getLastName() != null ? " " + session.getFaculty().getLastName() : "");

        return AttendanceSessionDto.builder()
                .id(session.getId())
                .publicId(session.getPublicId())
                .collegeId(session.getCollege().getId())
                .courseId(session.getCourse().getId())
                .courseCode(session.getCourse().getCode())
                .courseName(session.getCourse().getName())
                .sectionId(session.getSection().getId())
                .sectionName(session.getSection().getName())
                .facultyId(session.getFaculty().getId())
                .facultyName(facultyName)
                .roomId(session.getRoom() != null ? session.getRoom().getId() : null)
                .roomNumber(session.getRoom() != null ? session.getRoom().getRoomNumber() : null)
                .sessionDate(session.getSessionDate())
                .periodNumber(session.getPeriodNumber())
                .status(session.getStatus())
                .topic(session.getTopic())
                .createdAt(session.getCreatedAt())
                .build();
    }
}
