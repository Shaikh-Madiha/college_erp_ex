package in.college.erp.modules.attendance;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.entity.Semester;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.attendance.dto.AttendanceSessionDto;
import in.college.erp.modules.attendance.dto.AttendanceShortageAlertDto;
import in.college.erp.modules.attendance.dto.BulkAttendanceMarkRequest;
import in.college.erp.modules.attendance.dto.CreateAttendanceSessionRequest;
import in.college.erp.modules.attendance.dto.MarkAttendanceItem;
import in.college.erp.modules.attendance.dto.StudentAttendanceSummaryDto;
import in.college.erp.modules.attendance.entity.AttendanceRecord;
import in.college.erp.modules.attendance.entity.AttendanceSession;
import in.college.erp.modules.attendance.repository.AttendanceRecordRepository;
import in.college.erp.modules.attendance.repository.AttendanceSessionRepository;
import in.college.erp.modules.attendance.service.AttendanceServiceImpl;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.RoomRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceSessionRepository sessionRepository;

    @Mock
    private AttendanceRecordRepository recordRepository;

    @Mock
    private CollegeRepository collegeRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private SectionRepository sectionRepository;

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private InstitutionIsolationService isolationService;

    @InjectMocks
    private AttendanceServiceImpl attendanceService;

    private College college;
    private Department department;
    private Course course;
    private Section section;
    private Faculty faculty;
    private Student student1;
    private Student student2;
    private AttendanceSession session;
    private UUID sessionUuid;

    @BeforeEach
    void setUp() {
        college = College.builder().code("CX-ENG").name("Engineering College").build();
        college.setId(1L);
        college.setTenantId("default");

        department = Department.builder().code("CSE").name("Computer Science").college(college).build();
        department.setId(10L);

        course = Course.builder().code("CS101").name("Data Structures").department(department).credits(4).build();
        course.setId(101L);

        Program program = Program.builder().code("BTECH-CSE").name("B.Tech CSE").department(department).build();
        program.setId(50L);

        Semester semester = Semester.builder().program(program).semesterNumber(3).build();
        semester.setId(60L);

        section = Section.builder().name("Section A").capacity(60).semester(semester).build();
        section.setId(201L);

        faculty = Faculty.builder().employeeId("FAC-001").firstName("Rajesh").lastName("Kumar").email("rajesh@college.erp").college(college).department(department).designation("PROFESSOR").joiningDate(LocalDate.now()).build();
        faculty.setId(301L);

        student1 = Student.builder().college(college).enrolmentNo("ENR-001").firstName("Aarav").lastName("Sharma").email("aarav@college.erp").admissionDate(LocalDate.now()).build();
        student1.setId(501L);
        student1.setPublicId(UUID.randomUUID());

        student2 = Student.builder().college(college).enrolmentNo("ENR-002").firstName("Priya").lastName("Patel").email("priya@college.erp").admissionDate(LocalDate.now()).build();
        student2.setId(502L);
        student2.setPublicId(UUID.randomUUID());

        sessionUuid = UUID.randomUUID();
        session = AttendanceSession.builder()
                .college(college)
                .course(course)
                .section(section)
                .faculty(faculty)
                .sessionDate(LocalDate.now())
                .periodNumber(1)
                .status("SCHEDULED")
                .topic("Introduction to Linked Lists")
                .build();
        session.setId(901L);
        session.setPublicId(sessionUuid);
    }

    @Test
    @DisplayName("Create session auto-populates attendance roster for all students in section")
    void testCreateSessionSuccess() {
        CreateAttendanceSessionRequest request = CreateAttendanceSessionRequest.builder()
                .collegeId(1L)
                .courseId(101L)
                .sectionId(201L)
                .facultyId(301L)
                .sessionDate(LocalDate.now())
                .periodNumber(1)
                .topic("Introduction to Linked Lists")
                .build();

        when(isolationService.resolveEffectiveCollegeId(1L)).thenReturn(1L);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));
        when(courseRepository.findByIdAndIsDeletedFalse(101L)).thenReturn(Optional.of(course));
        when(sectionRepository.findById(201L)).thenReturn(Optional.of(section));
        when(facultyRepository.findByIdAndIsDeletedFalse(301L)).thenReturn(Optional.of(faculty));
        when(sessionRepository.existsByCourseIdAndSectionIdAndSessionDateAndPeriodNumberAndIsDeletedFalse(
                101L, 201L, LocalDate.now(), 1
        )).thenReturn(false);
        when(sessionRepository.save(any(AttendanceSession.class))).thenReturn(session);
        when(studentRepository.findBySectionIdAndIsDeletedFalse(201L)).thenReturn(List.of(student1, student2));

        AttendanceSessionDto result = attendanceService.createSession(request);

        assertNotNull(result);
        assertEquals(2, result.getTotalStudents());
        verify(recordRepository, times(1)).saveAll(anyList());
    }

    @Test
    @DisplayName("Bulk mark attendance updates student records and marks session completed")
    void testBulkMarkAttendance() {
        AttendanceRecord r1 = AttendanceRecord.builder().session(session).student(student1).status("PRESENT").version(0L).build();
        r1.setId(1001L);
        AttendanceRecord r2 = AttendanceRecord.builder().session(session).student(student2).status("PRESENT").version(0L).build();
        r2.setId(1002L);

        List<AttendanceRecord> records = new ArrayList<>(List.of(r1, r2));

        when(sessionRepository.findByPublicId(sessionUuid)).thenReturn(Optional.of(session));
        doNothing().when(isolationService).validateCurrentUserAccessToCollege(1L);
        when(recordRepository.findBySessionIdAndIsDeletedFalse(901L)).thenReturn(records);

        BulkAttendanceMarkRequest markReq = BulkAttendanceMarkRequest.builder()
                .records(List.of(
                        MarkAttendanceItem.builder().studentId(501L).status("PRESENT").build(),
                        MarkAttendanceItem.builder().studentId(502L).status("ABSENT").remarks("Medical leave").build()
                ))
                .build();

        AttendanceSessionDto result = attendanceService.bulkMarkAttendance(sessionUuid, markReq);

        assertNotNull(result);
        assertEquals("COMPLETED", result.getStatus());
        assertEquals(1, result.getPresentStudents());
        assertEquals(1, result.getAbsentStudents());
        assertEquals(50.0, result.getAttendancePercentage());
    }

    @Test
    @DisplayName("Shortage alerts detect students below 75% threshold")
    void testShortageAlerts() {
        Object[] row1 = new Object[]{501L, 101L, 10L, 6L}; // 60% attendance -> CRITICAL
        List<Object[]> mockRows = new ArrayList<>();
        mockRows.add(row1);
        when(isolationService.resolveEffectiveCollegeId(null)).thenReturn(1L);
        when(courseRepository.findByIdAndIsDeletedFalse(101L)).thenReturn(Optional.of(course));
        when(sectionRepository.findById(201L)).thenReturn(Optional.of(section));
        section.setSemester(in.college.erp.modules.academic.entity.Semester.builder()
                .program(in.college.erp.modules.academic.entity.Program.builder()
                        .department(department)
                        .build())
                .build());
        when(recordRepository.getAggregateAttendanceGrouped(1L, 101L, 201L)).thenReturn(mockRows);
        when(studentRepository.findByIdAndIsDeletedFalse(501L)).thenReturn(Optional.of(student1));

        List<AttendanceShortageAlertDto> alerts = attendanceService.getShortageAlerts(101L, 201L);

        assertNotNull(alerts);
        assertEquals(1, alerts.size());
        assertEquals("CRITICAL", alerts.get(0).getAlertLevel());
        assertEquals(60.0, alerts.get(0).getAttendancePercentage());
    }
}
