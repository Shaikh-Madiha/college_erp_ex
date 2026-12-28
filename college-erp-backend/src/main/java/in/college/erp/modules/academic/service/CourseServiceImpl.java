package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.common.response.PagedResponse;
import in.college.erp.modules.academic.dto.AllocationDto;
import in.college.erp.modules.academic.dto.AllocationRequest;
import in.college.erp.modules.academic.dto.CourseDto;
import in.college.erp.modules.academic.dto.CourseRequest;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.FacultyCourseAllocation;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.FacultyCourseAllocationRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final FacultyCourseAllocationRepository allocationRepository;
    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final FacultyRepository facultyRepository;
    private final SectionRepository sectionRepository;
    private final AcademicYearRepository academicYearRepository;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CourseDto> getCourses(
            Long requestedCollegeId,
            Long departmentId,
            Long programId,
            Integer semesterNumber,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDirection
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page index must be >= 0 and size between 1 and 100");
        }
        Long effectiveCollegeId = requestedCollegeId == null
                ? null
                : isolationService.resolveEffectiveCollegeId(requestedCollegeId);
        if (departmentId != null) {
            Department department = departmentRepository.findById(departmentId)
                    .filter(d -> !d.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));
            Long departmentCollegeId = department.getCollege().getId();
            isolationService.validateCurrentUserAccessToCollege(departmentCollegeId);
            if (effectiveCollegeId != null && !effectiveCollegeId.equals(departmentCollegeId)) {
                throw new IllegalArgumentException("Department does not belong to the requested institution");
            }
            effectiveCollegeId = departmentCollegeId;
        }
        if (programId != null) {
            Program program = programRepository.findById(programId)
                    .filter(p -> !p.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + programId));
            Long programCollegeId = program.getDepartment().getCollege().getId();
            isolationService.validateCurrentUserAccessToCollege(programCollegeId);
            if (effectiveCollegeId != null && !effectiveCollegeId.equals(programCollegeId)) {
                throw new IllegalArgumentException("Department and program must belong to the same institution");
            }
            if (effectiveCollegeId != null && !effectiveCollegeId.equals(programCollegeId)) {
                throw new IllegalArgumentException("Program does not belong to the requested institution");
            }
            effectiveCollegeId = programCollegeId;
        }
        if (effectiveCollegeId == null) {
            effectiveCollegeId = isolationService.resolveEffectiveCollegeId(null);
        }

        Sort sort = "DESC".equalsIgnoreCase(sortDirection) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        String trimmedSearch = (search != null && !search.trim().isEmpty())
                ? "%" + search.trim().toLowerCase() + "%"
                : null;

        Page<Course> coursePage = courseRepository.searchCourses(
                effectiveCollegeId, departmentId, programId, semesterNumber, trimmedSearch, pageable
        );
        return PagedResponse.of(coursePage, this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDto getCourseByPublicId(UUID publicId) {
        Course course = courseRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(course.getDepartment().getCollege().getId());
        return mapToDto(course);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDto getCourseById(Long id) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with ID: " + id));
        isolationService.validateCurrentUserAccessToCollege(course.getDepartment().getCollege().getId());
        return mapToDto(course);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> getCoursesByDepartment(Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());

        return courseRepository.findByDepartmentIdAndIsDeletedFalse(departmentId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    @Transactional
    public CourseDto createCourse(CourseRequest request) {
        Department department = departmentRepository.findById(request.getDepartmentId())
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + request.getDepartmentId()));
        isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());

        if (courseRepository.existsByDepartmentIdAndCodeAndIsDeletedFalse(department.getId(), request.getCode())) {
            throw new IllegalArgumentException("Course with code " + request.getCode() + " already exists in department");
        }

        Program program = null;
        if (request.getProgramId() != null) {
            program = programRepository.findById(request.getProgramId())
                    .filter(p -> !p.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + request.getProgramId()));
            if (!department.getCollege().getId().equals(program.getDepartment().getCollege().getId())) {
                throw new IllegalArgumentException("Program must belong to the same institution as the department");
            }
        }

        Course course = Course.builder()
                .department(department)
                .program(program)
                .code(request.getCode().trim().toUpperCase())
                .name(request.getName().trim())
                .credits(request.getCredits() != null ? request.getCredits() : 3)
                .courseType(request.getCourseType() != null ? request.getCourseType().toUpperCase() : "THEORY")
                .semesterNumber(request.getSemesterNumber() != null ? request.getSemesterNumber() : 1)
                .syllabus(request.getSyllabus())
                .build();
        course.setTenantId(department.getTenantId());

        Course saved = courseRepository.save(course);
        log.info("Registered new course/subject: {} ({})", saved.getName(), saved.getCode());
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public CourseDto updateCourse(UUID publicId, CourseRequest request) {
        Course course = courseRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(course.getDepartment().getCollege().getId());

        if (request.getDepartmentId() != null && !request.getDepartmentId().equals(course.getDepartment().getId())) {
            Department department = departmentRepository.findById(request.getDepartmentId())
                    .filter(d -> !d.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + request.getDepartmentId()));
            isolationService.validateCurrentUserAccessToCollege(department.getCollege().getId());
            course.setDepartment(department);
            course.setTenantId(department.getTenantId());
        }

        Long targetCollegeId = course.getDepartment().getCollege().getId();
        if (request.getProgramId() != null) {
            Program program = programRepository.findById(request.getProgramId())
                    .filter(p -> !p.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + request.getProgramId()));
            if (!targetCollegeId.equals(program.getDepartment().getCollege().getId())) {
                throw new IllegalArgumentException("Program must belong to the same institution as the department");
            }
            course.setProgram(program);
        } else if (course.getProgram() != null
                && !targetCollegeId.equals(course.getProgram().getDepartment().getCollege().getId())) {
            throw new IllegalArgumentException("Existing program does not belong to the new department's institution");
        }

        course.setCode(request.getCode().trim().toUpperCase());
        course.setName(request.getName().trim());
        if (request.getCredits() != null) course.setCredits(request.getCredits());
        if (request.getCourseType() != null) course.setCourseType(request.getCourseType().toUpperCase());
        if (request.getSemesterNumber() != null) course.setSemesterNumber(request.getSemesterNumber());
        if (request.getSyllabus() != null) course.setSyllabus(request.getSyllabus());

        Course updated = courseRepository.save(course);
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void deleteCourse(UUID publicId) {
        Course course = courseRepository.findByPublicId(publicId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(course.getDepartment().getCollege().getId());
        course.setDeleted(true);
        courseRepository.save(course);
        log.info("Soft-deleted course with publicId: {}", publicId);
    }

    @Override
    @Transactional
    public AllocationDto allocateFaculty(AllocationRequest request) {
        Faculty faculty = facultyRepository.findByIdAndIsDeletedFalse(request.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with ID: " + request.getFacultyId()));
        Long facultyCollegeId = faculty.getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(facultyCollegeId);

        Course course = courseRepository.findByIdAndIsDeletedFalse(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with ID: " + request.getCourseId()));
        if (!facultyCollegeId.equals(course.getDepartment().getCollege().getId())) {
            throw new IllegalArgumentException("Course does not belong to the faculty member's institution");
        }

        Section section = null;
        if (request.getSectionId() != null) {
            section = sectionRepository.findById(request.getSectionId())
                    .filter(s -> !s.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Section not found with ID: " + request.getSectionId()));
            if (!facultyCollegeId.equals(section.getSemester().getProgram().getDepartment().getCollege().getId())) {
                throw new IllegalArgumentException("Section does not belong to the faculty member's institution");
            }
        }

        AcademicYear academicYear = null;
        if (request.getAcademicYearId() != null) {
            academicYear = academicYearRepository.findById(request.getAcademicYearId())
                    .filter(ay -> !ay.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Academic Year not found with ID: " + request.getAcademicYearId()));
            if (academicYear.getCollege() != null && !facultyCollegeId.equals(academicYear.getCollege().getId())) {
                throw new IllegalArgumentException("Academic year does not belong to the faculty member's institution");
            }
        }

        boolean exists = allocationRepository.existsByFacultyIdAndCourseIdAndSectionIdAndAcademicYearIdAndIsDeletedFalse(
                faculty.getId(), course.getId(), section != null ? section.getId() : null, academicYear != null ? academicYear.getId() : null
        );
        if (exists) {
            throw new IllegalArgumentException("Faculty is already allocated to this course/section for the given academic year");
        }

        FacultyCourseAllocation allocation = FacultyCourseAllocation.builder()
                .faculty(faculty)
                .course(course)
                .section(section)
                .academicYear(academicYear)
                .build();
        allocation.setTenantId(faculty.getTenantId());

        FacultyCourseAllocation saved = allocationRepository.save(allocation);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ALLOCATION")
                .action("CREATED")
                .entityId(saved.getId())
                .entityPublicId(saved.getPublicId())
                .tenantId(saved.getTenantId())
                .collegeId(faculty.getCollege().getId())
                .departmentId(course.getDepartment().getId())
                .courseId(course.getId())
                .sectionId(section != null ? section.getId() : null)
                .facultyUserId(faculty.getUser() != null ? faculty.getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Course allocated: " + course.getCode() + " → " + faculty.getFirstName())
                .build());
        return mapToAllocationDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocationDto> getAllocationsByFaculty(Long facultyId) {
        Faculty faculty = facultyRepository.findByIdAndIsDeletedFalse(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found with ID: " + facultyId));
        isolationService.validateCurrentUserAccessToCollege(faculty.getCollege().getId());

        return allocationRepository.findByFacultyIdAndIsDeletedFalse(facultyId).stream()
                .map(this::mapToAllocationDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocationDto> getAllocationsByCourse(Long courseId) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with ID: " + courseId));
        isolationService.validateCurrentUserAccessToCollege(course.getDepartment().getCollege().getId());

        return allocationRepository.findByCourseIdAndIsDeletedFalse(courseId).stream()
                .map(this::mapToAllocationDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocationDto> getAllocationsByCollege(Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return allocationRepository.findByCollegeIdAndIsDeletedFalse(effectiveCollegeId).stream()
                .map(this::mapToAllocationDto)
                .toList();
    }

    @Override
    @Transactional
    public void removeAllocation(UUID publicId) {
        FacultyCourseAllocation allocation = allocationRepository.findByPublicId(publicId)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found with UUID: " + publicId));
        isolationService.validateCurrentUserAccessToCollege(allocation.getFaculty().getCollege().getId());
        allocation.setDeleted(true);
        allocationRepository.save(allocation);
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("ALLOCATION")
                .action("DELETED")
                .entityId(allocation.getId())
                .entityPublicId(allocation.getPublicId())
                .tenantId(allocation.getTenantId())
                .collegeId(allocation.getFaculty().getCollege().getId())
                .departmentId(allocation.getCourse().getDepartment().getId())
                .courseId(allocation.getCourse().getId())
                .sectionId(allocation.getSection() != null ? allocation.getSection().getId() : null)
                .facultyUserId(allocation.getFaculty().getUser() != null ? allocation.getFaculty().getUser().getId() : null)
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Course allocation removed: " + allocation.getCourse().getCode())
                .build());
    }

    private CourseDto mapToDto(Course course) {
        return CourseDto.builder()
                .id(course.getId())
                .publicId(course.getPublicId())
                .departmentId(course.getDepartment().getId())
                .departmentCode(course.getDepartment().getCode())
                .departmentName(course.getDepartment().getName())
                .programId(course.getProgram() != null ? course.getProgram().getId() : null)
                .programCode(course.getProgram() != null ? course.getProgram().getCode() : null)
                .programName(course.getProgram() != null ? course.getProgram().getName() : null)
                .code(course.getCode())
                .name(course.getName())
                .credits(course.getCredits())
                .courseType(course.getCourseType())
                .semesterNumber(course.getSemesterNumber())
                .syllabus(course.getSyllabus())
                .createdAt(course.getCreatedAt())
                .updatedAt(course.getUpdatedAt())
                .build();
    }

    private AllocationDto mapToAllocationDto(FacultyCourseAllocation allocation) {
        String facultyName = allocation.getFaculty().getFirstName();
        if (allocation.getFaculty().getLastName() != null) {
            facultyName += " " + allocation.getFaculty().getLastName();
        }

        return AllocationDto.builder()
                .id(allocation.getId())
                .publicId(allocation.getPublicId())
                .facultyId(allocation.getFaculty().getId())
                .facultyEmployeeId(allocation.getFaculty().getEmployeeId())
                .facultyName(facultyName)
                .courseId(allocation.getCourse().getId())
                .courseCode(allocation.getCourse().getCode())
                .courseName(allocation.getCourse().getName())
                .sectionId(allocation.getSection() != null ? allocation.getSection().getId() : null)
                .sectionName(allocation.getSection() != null ? allocation.getSection().getName() : null)
                .academicYearId(allocation.getAcademicYear() != null ? allocation.getAcademicYear().getId() : null)
                .academicYearName(allocation.getAcademicYear() != null ? allocation.getAcademicYear().getYearName() : null)
                .createdAt(allocation.getCreatedAt())
                .build();
    }
}
