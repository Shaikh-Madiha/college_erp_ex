package in.college.erp.modules.student;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.BranchRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.file.service.FileStorageService;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.dto.StudentDto;
import in.college.erp.modules.student.dto.StudentRequest;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentDocumentRepository;
import in.college.erp.modules.student.repository.StudentRepository;
import in.college.erp.modules.student.service.StudentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private StudentDocumentRepository documentRepository;

    @Mock
    private CollegeRepository collegeRepository;

    @Mock
    private ProgramRepository programRepository;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private SectionRepository sectionRepository;

    @Mock
    private AcademicYearRepository academicYearRepository;

    @Mock
    private InstitutionIsolationService isolationService;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private StudentServiceImpl studentService;

    private College college;
    private Department department;
    private Program program;
    private Student student;
    private UUID studentUuid;

    @BeforeEach
    void setUp() {
        college = College.builder()
                .code("CX-ENG")
                .name("CodeX College of Engineering")
                .build();
        college.setId(1L);
        college.setTenantId("default");

        department = Department.builder()
                .code("CSE")
                .name("Computer Science and Engineering")
                .college(college)
                .build();
        department.setId(10L);

        program = Program.builder()
                .code("BTECH-CSE")
                .name("B.Tech in Computer Science")
                .department(department)
                .build();
        program.setId(100L);

        studentUuid = UUID.randomUUID();
        student = Student.builder()
                .college(college)
                .program(program)
                .enrolmentNo("ENR-2026-C01-P100-0001")
                .firstName("Aarav")
                .lastName("Sharma")
                .email("aarav.sharma@example.com")
                .phoneNumber("+91-9876543210")
                .admissionDate(LocalDate.of(2026, 8, 1))
                .currentSemester(1)
                .status("ACTIVE")
                .build();
        student.setId(500L);
        student.setPublicId(studentUuid);
        student.setTenantId("default");
    }

    @Test
    @DisplayName("Create student generates auto-enrolment number and saves successfully")
    void testCreateStudentSuccess() {
        StudentRequest request = StudentRequest.builder()
                .collegeId(1L)
                .programId(100L)
                .firstName("Aarav")
                .lastName("Sharma")
                .email("aarav.sharma@example.com")
                .admissionDate(LocalDate.of(2026, 8, 1))
                .currentSemester(1)
                .build();

        when(isolationService.resolveEffectiveCollegeId(1L)).thenReturn(1L);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));
        when(programRepository.findById(100L)).thenReturn(Optional.of(program));
        when(studentRepository.existsByEmailAndIsDeletedFalse("aarav.sharma@example.com")).thenReturn(false);
        when(studentRepository.nextEnrolmentSequenceValue()).thenReturn(1L);
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student s = invocation.getArgument(0);
            s.setId(500L);
            s.setPublicId(studentUuid);
            return s;
        });

        StudentDto result = studentService.createStudent(request);

        assertNotNull(result);
        assertEquals("Aarav", result.getFirstName());
        assertEquals("Aarav Sharma", result.getFullName());
        assertTrue(result.getEnrolmentNo().startsWith("ENR-"));
        verify(studentRepository, times(1)).save(any(Student.class));
    }

    @Test
    @DisplayName("Get student by UUID returns correct profile")
    void testGetStudentByPublicId() {
        when(studentRepository.findByPublicId(studentUuid)).thenReturn(Optional.of(student));
        doNothing().when(isolationService).validateCurrentUserAccessToCollege(1L);

        StudentDto result = studentService.getStudentByPublicId(studentUuid);

        assertNotNull(result);
        assertEquals(studentUuid, result.getPublicId());
        assertEquals("aarav.sharma@example.com", result.getEmail());
    }

    @Test
    @DisplayName("Get student by non-existent UUID throws ResourceNotFoundException")
    void testGetStudentNotFound() {
        UUID unknown = UUID.randomUUID();
        when(studentRepository.findByPublicId(unknown)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> studentService.getStudentByPublicId(unknown));
    }
}
