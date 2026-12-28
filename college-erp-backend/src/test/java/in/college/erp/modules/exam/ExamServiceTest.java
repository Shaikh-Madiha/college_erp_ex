package in.college.erp.modules.exam;

import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.exam.dto.BulkMarksEntryRequest;
import in.college.erp.modules.exam.dto.ExamStatsDto;
import in.college.erp.modules.exam.dto.ExamTermDto;
import in.college.erp.modules.exam.dto.MarkEntryItem;
import in.college.erp.modules.exam.dto.StudentExamMarkDto;
import in.college.erp.modules.exam.entity.CourseExam;
import in.college.erp.modules.exam.entity.ExamTerm;
import in.college.erp.modules.exam.entity.StudentExamMark;
import in.college.erp.modules.exam.entity.StudentSgpaRecord;
import in.college.erp.modules.exam.repository.CourseExamRepository;
import in.college.erp.modules.exam.repository.ExamTermRepository;
import in.college.erp.modules.exam.repository.GradingRuleRepository;
import in.college.erp.modules.exam.repository.StudentExamMarkRepository;
import in.college.erp.modules.exam.repository.StudentSgpaRecordRepository;
import in.college.erp.modules.exam.service.ExamServiceImpl;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamServiceTest {

    @Mock
    private ExamTermRepository examTermRepository;

    @Mock
    private CourseExamRepository courseExamRepository;

    @Mock
    private StudentExamMarkRepository studentExamMarkRepository;

    @Mock
    private StudentSgpaRecordRepository studentSgpaRecordRepository;

    @Mock
    private GradingRuleRepository gradingRuleRepository;

    @Mock
    private CollegeRepository collegeRepository;

    @Mock
    private AcademicYearRepository academicYearRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private ProgramRepository programRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private InstitutionIsolationService isolationService;

    @InjectMocks
    private ExamServiceImpl examService;

    @Test
    @DisplayName("Should list active exam terms")
    void testGetExamTerms() {
        College college = College.builder().code("CX-ENG").name("CodeX College").build();
        college.setId(1L);

        AcademicYear academicYear = AcademicYear.builder().yearName("2026-2027").build();
        academicYear.setId(1L);

        ExamTerm term = ExamTerm.builder()
                .college(college)
                .academicYear(academicYear)
                .name("Mid-Term Fall 2026")
                .termType("MID_TERM")
                .status("COMPLETED")
                .build();
        term.setId(10L);
        term.setPublicId(UUID.randomUUID());

        when(isolationService.resolveEffectiveCollegeId(1L)).thenReturn(1L);
        when(examTermRepository.findByCollegeIdAndIsDeletedFalse(1L)).thenReturn(List.of(term));

        List<ExamTermDto> terms = examService.getExamTerms(1L);
        assertNotNull(terms);
        assertEquals(1, terms.size());
        assertEquals("Mid-Term Fall 2026", terms.get(0).getName());
        assertEquals("2026-2027", terms.get(0).getAcademicYearName());
    }

    @Test
    @DisplayName("Should record bulk student marks with automatic grade point mapping")
    void testRecordBulkMarks() {
        College college = College.builder().code("CX-ENG").name("CodeX College").build();
        college.setId(1L);

        ExamTerm term = ExamTerm.builder().college(college).name("Mid-Term").termType("MID_TERM").build();
        term.setId(10L);

        Course course = Course.builder().code("CS101").name("Data Structures").credits(4).build();
        course.setId(5L);

        CourseExam ce = CourseExam.builder()
                .examTerm(term)
                .course(course)
                .maxMarks(50)
                .passingMarks(20)
                .weightage(30)
                .build();
        ce.setId(20L);

        Student student = Student.builder()
                .college(college)
                .enrolmentNo("ENR-001")
                .firstName("Aarav")
                .lastName("Sharma")
                .build();
        student.setId(100L);

        when(courseExamRepository.findById(20L)).thenReturn(Optional.of(ce));
        when(studentRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(student));
        when(studentExamMarkRepository.findByCourseExamIdAndStudentIdAndIsDeletedFalse(20L, 100L)).thenReturn(Optional.empty());
        when(studentExamMarkRepository.save(any(StudentExamMark.class))).thenAnswer(invocation -> {
            StudentExamMark m = invocation.getArgument(0);
            m.setId(300L);
            m.setPublicId(UUID.randomUUID());
            return m;
        });

        MarkEntryItem item = MarkEntryItem.builder()
                .studentId(100L)
                .marksObtained(BigDecimal.valueOf(46.00))
                .isAbsent(false)
                .remarks("Regular")
                .build();

        BulkMarksEntryRequest request = BulkMarksEntryRequest.builder()
                .courseExamId(20L)
                .entries(List.of(item))
                .build();

        List<StudentExamMarkDto> marks = examService.recordBulkMarks(request);
        assertNotNull(marks);
        assertEquals(1, marks.size());
        // 46 / 50 = 92% -> Grade O, 10 Grade Points
        assertEquals("O", marks.get(0).getGradeLetter());
        assertEquals(10, marks.get(0).getGradePoint());
    }

    @Test
    @DisplayName("Should retrieve exam module KPI statistics")
    void testGetExamStats() {
        when(isolationService.resolveEffectiveCollegeId(1L)).thenReturn(1L);
        when(examTermRepository.countByCollegeIdAndIsDeletedFalse(1L)).thenReturn(2L);
        when(courseExamRepository.countByExamTerm_College_IdAndIsDeletedFalse(1L)).thenReturn(6L);
        when(studentExamMarkRepository.countActiveMarksByCollege(1L)).thenReturn(1420L);

        StudentSgpaRecord r1 = StudentSgpaRecord.builder().sgpa(BigDecimal.valueOf(9.0)).status("PASS").build();
        StudentSgpaRecord r2 = StudentSgpaRecord.builder().sgpa(BigDecimal.valueOf(8.0)).status("PASS").build();
        when(studentSgpaRecordRepository.findByStudent_College_IdAndIsDeletedFalse(1L)).thenReturn(List.of(r1, r2));

        ExamStatsDto stats = examService.getExamStats(1L);
        assertNotNull(stats);
        assertEquals(2L, stats.getTotalExamTerms());
        assertEquals(6L, stats.getTotalCourseExams());
        assertEquals(1420L, stats.getTotalMarksRecorded());
        assertEquals(BigDecimal.valueOf(8.50).setScale(2, RoundingMode.HALF_UP), stats.getAverageSgpa());
        assertEquals(100.0, stats.getOverallPassPercentage());
    }
}
