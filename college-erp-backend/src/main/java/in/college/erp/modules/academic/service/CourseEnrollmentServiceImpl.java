package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.dto.BulkCohortEnrollmentRequest;
import in.college.erp.modules.academic.dto.CourseEnrollmentDto;
import in.college.erp.modules.academic.dto.CourseEnrollmentRequest;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.CourseEnrollment;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.CourseEnrollmentRepository;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CourseEnrollmentServiceImpl implements CourseEnrollmentService {

    private final CourseEnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final AcademicYearRepository academicYearRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<CourseEnrollmentDto> getEnrollmentsByStudent(Long studentId) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", studentId));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        return enrollmentRepository.findByStudentIdAndIsDeletedFalse(studentId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseEnrollmentDto> getEnrollmentsByCourse(Long courseId) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course", "id", courseId));
        isolationService.validateCurrentUserAccessToCollege(course.getDepartment().getCollege().getId());
        return enrollmentRepository.findByCourseIdAndIsDeletedFalse(courseId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseEnrollmentDto> getEnrollmentsByCollege(Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        return enrollmentRepository.findByCollegeIdAndIsDeletedFalse(effectiveCollegeId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public CourseEnrollmentDto enrollStudent(CourseEnrollmentRequest request) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", request.getStudentId()));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());

        Course course = courseRepository.findByIdAndIsDeletedFalse(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", "id", request.getCourseId()));

        AcademicYear academicYear = resolveAcademicYear(student.getCollege().getId(), request.getAcademicYearId());

        if (enrollmentRepository.existsByStudentIdAndCourseIdAndAcademicYearIdAndIsDeletedFalse(
                student.getId(), course.getId(), academicYear.getId())) {
            throw new IllegalArgumentException("Student is already enrolled in this course for the selected academic year");
        }

        int semester = request.getSemesterNumber() != null
                ? request.getSemesterNumber()
                : (student.getCurrentSemester() != null ? student.getCurrentSemester() : course.getSemesterNumber());

        CourseEnrollment enrollment = CourseEnrollment.builder()
                .college(student.getCollege())
                .student(student)
                .course(course)
                .academicYear(academicYear)
                .semesterNumber(semester)
                .status("ENROLLED")
                .enrolledAt(Instant.now())
                .build();
        enrollment.setTenantId(student.getTenantId());

        return toDto(enrollmentRepository.save(enrollment));
    }

    @Override
    @Transactional
    public int bulkEnrollCohort(BulkCohortEnrollmentRequest request) {
        Course course = courseRepository.findByIdAndIsDeletedFalse(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", "id", request.getCourseId()));
        Long collegeId = course.getDepartment().getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(collegeId);

        AcademicYear academicYear = resolveAcademicYear(collegeId, request.getAcademicYearId());

        List<Student> students;
        if (request.getSectionId() != null) {
            students = studentRepository.findBySectionIdAndIsDeletedFalse(request.getSectionId());
        } else if (request.getProgramId() != null && request.getSemesterNumber() != null) {
            students = studentRepository.findByProgramIdAndCurrentSemesterAndIsDeletedFalse(
                    request.getProgramId(), request.getSemesterNumber());
        } else if (request.getProgramId() != null) {
            students = studentRepository.findByProgramIdAndIsDeletedFalse(request.getProgramId());
        } else {
            students = studentRepository.findByCollegeIdAndIsDeletedFalse(collegeId,
                    org.springframework.data.domain.PageRequest.of(0, 500)).getContent();
        }

        int count = 0;
        for (Student student : students) {
            if (!enrollmentRepository.existsByStudentIdAndCourseIdAndAcademicYearIdAndIsDeletedFalse(
                    student.getId(), course.getId(), academicYear.getId())) {
                CourseEnrollment enrollment = CourseEnrollment.builder()
                        .college(student.getCollege())
                        .student(student)
                        .course(course)
                        .academicYear(academicYear)
                        .semesterNumber(request.getSemesterNumber() != null
                                ? request.getSemesterNumber()
                                : course.getSemesterNumber())
                        .status("ENROLLED")
                        .enrolledAt(Instant.now())
                        .build();
                enrollment.setTenantId(student.getTenantId());
                enrollmentRepository.save(enrollment);
                count++;
            }
        }
        return count;
    }

    @Override
    @Transactional
    public void dropEnrollment(UUID publicId) {
        CourseEnrollment enrollment = enrollmentRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("CourseEnrollment", "publicId", publicId));
        isolationService.validateCurrentUserAccessToCollege(enrollment.getCollege().getId());
        enrollment.setDeleted(true);
        enrollment.setStatus("DROPPED");
        enrollmentRepository.save(enrollment);
    }

    private AcademicYear resolveAcademicYear(Long collegeId, Long academicYearId) {
        if (academicYearId != null) {
            return academicYearRepository.findByIdAndIsDeletedFalse(academicYearId)
                    .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "id", academicYearId));
        }
        return academicYearRepository.findByCollegeIdAndIsCurrentTrueAndIsDeletedFalse(collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Active academic year not configured for college " + collegeId));
    }

    private CourseEnrollmentDto toDto(CourseEnrollment e) {
        String sName = e.getStudent().getFirstName()
                + (e.getStudent().getLastName() != null ? " " + e.getStudent().getLastName() : "");
        return CourseEnrollmentDto.builder()
                .id(e.getId())
                .publicId(e.getPublicId())
                .collegeId(e.getCollege().getId())
                .studentId(e.getStudent().getId())
                .studentName(sName)
                .enrolmentNo(e.getStudent().getEnrolmentNo())
                .courseId(e.getCourse().getId())
                .courseCode(e.getCourse().getCode())
                .courseName(e.getCourse().getName())
                .credits(e.getCourse().getCredits())
                .academicYearId(e.getAcademicYear().getId())
                .academicYearName(e.getAcademicYear().getYearName())
                .semesterNumber(e.getSemesterNumber())
                .status(e.getStatus())
                .enrolledAt(e.getEnrolledAt())
                .build();
    }
}
