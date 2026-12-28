package in.college.erp.modules.academic.service;

import in.college.erp.modules.academic.dto.AssignmentDto;
import in.college.erp.modules.academic.dto.AssignmentRequest;
import in.college.erp.modules.academic.dto.AssignmentSubmissionDto;
import in.college.erp.modules.academic.dto.AssignmentSubmissionRequest;
import in.college.erp.modules.academic.dto.GradeSubmissionRequest;

import java.util.List;
import java.util.UUID;

public interface AssignmentService {

    List<AssignmentDto> getAssignmentsByFaculty(Long facultyId);

    List<AssignmentDto> getAssignmentsForStudent(Long studentId);

    List<AssignmentDto> getAssignmentsByCourse(Long courseId);

    AssignmentDto getAssignmentByPublicId(UUID publicId);

    AssignmentDto createAssignment(AssignmentRequest request);

    AssignmentDto publishAssignment(UUID publicId);

    AssignmentDto closeAssignment(UUID publicId);

    AssignmentSubmissionDto submitAssignment(UUID assignmentPublicId, AssignmentSubmissionRequest request);

    List<AssignmentSubmissionDto> getSubmissionsForAssignment(UUID assignmentPublicId);

    AssignmentSubmissionDto gradeSubmission(UUID submissionPublicId, GradeSubmissionRequest request);
}
