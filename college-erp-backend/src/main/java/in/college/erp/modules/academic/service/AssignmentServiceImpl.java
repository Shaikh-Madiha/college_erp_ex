package in.college.erp.modules.academic.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.dto.AssignmentDto;
import in.college.erp.modules.academic.dto.AssignmentRequest;
import in.college.erp.modules.academic.dto.AssignmentSubmissionDto;
import in.college.erp.modules.academic.dto.AssignmentSubmissionRequest;
import in.college.erp.modules.academic.dto.GradeSubmissionRequest;
import in.college.erp.modules.academic.entity.Assignment;
import in.college.erp.modules.academic.entity.AssignmentSubmission;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.repository.AssignmentRepository;
import in.college.erp.modules.academic.repository.AssignmentSubmissionRepository;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AssignmentServiceImpl implements AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentDto> getAssignmentsByFaculty(Long facultyId) {
        return assignmentRepository.findByFacultyIdAndIsDeletedFalseOrderByDueDateDesc(facultyId)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentDto> getAssignmentsForStudent(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        List<Assignment> assignments;
        if (student.getSection() != null) {
            assignments = assignmentRepository.findPublishedBySectionId(student.getSection().getId());
        } else if (student.getProgram() != null) {
            assignments = assignmentRepository.findPublishedByProgramId(student.getProgram().getId());
        } else {
            assignments = assignmentRepository.findByStatusAndIsDeletedFalse("PUBLISHED");
        }
        return assignments.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentDto> getAssignmentsByCourse(Long courseId) {
        return assignmentRepository.findByCourseIdAndIsDeletedFalseOrderByDueDateDesc(courseId)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AssignmentDto getAssignmentByPublicId(UUID publicId) {
        Assignment assignment = assignmentRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        return mapToDto(assignment);
    }

    @Override
    @Transactional
    public AssignmentDto createAssignment(AssignmentRequest request) {
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        Faculty faculty = facultyRepository.findById(request.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));

        Section section = null;
        if (request.getSectionId() != null) {
            section = sectionRepository.findById(request.getSectionId()).orElse(null);
        }

        Assignment assignment = Assignment.builder()
                .course(course)
                .section(section)
                .faculty(faculty)
                .title(request.getTitle())
                .description(request.getDescription())
                .attachmentUrl(request.getAttachmentUrl())
                .dueDate(request.getDueDate())
                .maxMarks(request.getMaxMarks())
                .status(request.getStatus() != null ? request.getStatus() : "DRAFT")
                .build();

        return mapToDto(assignmentRepository.save(assignment));
    }

    @Override
    @Transactional
    public AssignmentDto publishAssignment(UUID publicId) {
        Assignment assignment = assignmentRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        assignment.setStatus("PUBLISHED");
        return mapToDto(assignmentRepository.save(assignment));
    }

    @Override
    @Transactional
    public AssignmentDto closeAssignment(UUID publicId) {
        Assignment assignment = assignmentRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        assignment.setStatus("CLOSED");
        return mapToDto(assignmentRepository.save(assignment));
    }

    @Override
    @Transactional
    public AssignmentSubmissionDto submitAssignment(UUID assignmentPublicId, AssignmentSubmissionRequest request) {
        Assignment assignment = assignmentRepository.findByPublicIdAndIsDeletedFalse(assignmentPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        AssignmentSubmission submission = submissionRepository
                .findByAssignmentIdAndStudentIdAndIsDeletedFalse(assignment.getId(), student.getId())
                .orElse(AssignmentSubmission.builder()
                        .assignment(assignment)
                        .student(student)
                        .build());

        submission.setSubmissionText(request.getSubmissionText());
        submission.setAttachmentUrl(request.getAttachmentUrl());
        submission.setSubmittedAt(Instant.now());
        submission.setStatus(Instant.now().isAfter(assignment.getDueDate()) ? "LATE" : "SUBMITTED");

        return mapSubmissionToDto(submissionRepository.save(submission));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentSubmissionDto> getSubmissionsForAssignment(UUID assignmentPublicId) {
        Assignment assignment = assignmentRepository.findByPublicIdAndIsDeletedFalse(assignmentPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        return submissionRepository.findByAssignmentIdAndIsDeletedFalseOrderBySubmittedAtDesc(assignment.getId())
                .stream().map(this::mapSubmissionToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AssignmentSubmissionDto gradeSubmission(UUID submissionPublicId, GradeSubmissionRequest request) {
        AssignmentSubmission submission = submissionRepository.findByPublicIdAndIsDeletedFalse(submissionPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found"));

        submission.setMarksObtained(request.getMarksObtained());
        submission.setFeedback(request.getFeedback());
        submission.setStatus("GRADED");

        return mapSubmissionToDto(submissionRepository.save(submission));
    }

    private AssignmentDto mapToDto(Assignment a) {
        List<AssignmentSubmission> submissions = submissionRepository.findByAssignmentIdAndIsDeletedFalseOrderBySubmittedAtDesc(a.getId());
        long gradedCount = submissions.stream().filter(s -> "GRADED".equals(s.getStatus())).count();

        return AssignmentDto.builder()
                .id(a.getId())
                .publicId(a.getPublicId())
                .courseId(a.getCourse().getId())
                .courseCode(a.getCourse().getCode())
                .courseName(a.getCourse().getName())
                .sectionId(a.getSection() != null ? a.getSection().getId() : null)
                .sectionName(a.getSection() != null ? a.getSection().getName() : "All Cohorts")
                .facultyId(a.getFaculty().getId())
                .facultyName(a.getFaculty().getFirstName() + " " + (a.getFaculty().getLastName() != null ? a.getFaculty().getLastName() : ""))
                .title(a.getTitle())
                .description(a.getDescription())
                .attachmentUrl(a.getAttachmentUrl())
                .dueDate(a.getDueDate())
                .maxMarks(a.getMaxMarks())
                .status(a.getStatus())
                .createdAt(a.getCreatedAt())
                .submissionCount((long) submissions.size())
                .gradedCount(gradedCount)
                .build();
    }

    private AssignmentSubmissionDto mapSubmissionToDto(AssignmentSubmission s) {
        return AssignmentSubmissionDto.builder()
                .id(s.getId())
                .publicId(s.getPublicId())
                .assignmentId(s.getAssignment().getId())
                .assignmentTitle(s.getAssignment().getTitle())
                .studentId(s.getStudent().getId())
                .studentName(s.getStudent().getFirstName() + " " + (s.getStudent().getLastName() != null ? s.getStudent().getLastName() : ""))
                .enrolmentNo(s.getStudent().getEnrolmentNo())
                .rollNumber(s.getStudent().getRollNumber())
                .submissionText(s.getSubmissionText())
                .attachmentUrl(s.getAttachmentUrl())
                .submittedAt(s.getSubmittedAt())
                .marksObtained(s.getMarksObtained())
                .maxMarks(s.getAssignment().getMaxMarks())
                .feedback(s.getFeedback())
                .status(s.getStatus())
                .build();
    }
}
