package in.college.erp.modules.faculty;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.faculty.dto.FacultyDto;
import in.college.erp.modules.faculty.dto.FacultyRequest;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.faculty.service.FacultyServiceImpl;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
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
class FacultyServiceTest {

    @Mock
    private FacultyRepository facultyRepository;

    @Mock
    private CollegeRepository collegeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private InstitutionIsolationService isolationService;

    @InjectMocks
    private FacultyServiceImpl facultyService;

    private College college;
    private Department department;
    private Faculty faculty;
    private UUID facultyUuid;

    @BeforeEach
    void setUp() {
        college = College.builder().code("CX-ENG").name("Engineering College").build();
        college.setId(1L);
        college.setTenantId("default");

        department = Department.builder().code("CSE").name("Computer Science").college(college).build();
        department.setId(10L);

        facultyUuid = UUID.randomUUID();
        faculty = Faculty.builder()
                .college(college)
                .department(department)
                .employeeId("FAC-2026-C01-D10-001")
                .firstName("Dr. Vikram")
                .lastName("Sarabhai")
                .email("vikram.sarabhai@college.erp")
                .designation("PROFESSOR")
                .qualification("Ph.D in AI")
                .specialization("Distributed Computing")
                .joiningDate(LocalDate.of(2020, 1, 15))
                .status("ACTIVE")
                .build();
        faculty.setId(101L);
        faculty.setPublicId(facultyUuid);
        faculty.setTenantId("default");
    }

    @Test
    @DisplayName("Create faculty generates auto employee ID and saves correctly")
    void testCreateFacultySuccess() {
        FacultyRequest request = FacultyRequest.builder()
                .collegeId(1L)
                .departmentId(10L)
                .firstName("Dr. Vikram")
                .lastName("Sarabhai")
                .email("vikram.sarabhai@college.erp")
                .designation("PROFESSOR")
                .joiningDate(LocalDate.of(2020, 1, 15))
                .build();

        when(isolationService.resolveEffectiveCollegeId(1L)).thenReturn(1L);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));
        when(departmentRepository.findById(10L)).thenReturn(Optional.of(department));
        when(facultyRepository.existsByEmailAndIsDeletedFalse("vikram.sarabhai@college.erp")).thenReturn(false);
        when(facultyRepository.countByCollegeIdAndDepartmentId(1L, 10L)).thenReturn(0L);
        when(facultyRepository.save(any(Faculty.class))).thenAnswer(invocation -> {
            Faculty f = invocation.getArgument(0);
            f.setId(101L);
            f.setPublicId(facultyUuid);
            return f;
        });

        FacultyDto result = facultyService.createFaculty(request);

        assertNotNull(result);
        assertEquals("Dr. Vikram", result.getFirstName());
        assertEquals("Dr. Vikram Sarabhai", result.getFullName());
        assertTrue(result.getEmployeeId().startsWith("FAC-"));
        verify(facultyRepository, times(1)).save(any(Faculty.class));
    }

    @Test
    @DisplayName("Get faculty by UUID returns correct faculty details")
    void testGetFacultyByPublicId() {
        when(facultyRepository.findByPublicId(facultyUuid)).thenReturn(Optional.of(faculty));
        doNothing().when(isolationService).validateCurrentUserAccessToCollege(1L);

        FacultyDto result = facultyService.getFacultyByPublicId(facultyUuid);

        assertNotNull(result);
        assertEquals(facultyUuid, result.getPublicId());
        assertEquals("PROFESSOR", result.getDesignation());
    }

    @Test
    @DisplayName("Get faculty by non-existent UUID throws ResourceNotFoundException")
    void testGetFacultyNotFound() {
        UUID unknown = UUID.randomUUID();
        when(facultyRepository.findByPublicId(unknown)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> facultyService.getFacultyByPublicId(unknown));
    }
}
