package in.college.erp.modules.exam.service;

import in.college.erp.modules.exam.dto.CreateOnlineExamRequest;
import in.college.erp.modules.exam.dto.OnlineExamDto;
import in.college.erp.modules.exam.dto.StudentExamAttemptDto;
import in.college.erp.modules.exam.dto.SubmitExamAnswersRequest;

import java.util.List;
import java.util.UUID;

public interface OnlineExamService {

    List<OnlineExamDto> getExamsByFaculty(Long facultyId);

    List<OnlineExamDto> getAvailableExamsForStudent(Long studentId);

    OnlineExamDto getExamByPublicId(UUID publicId);

    OnlineExamDto createOnlineExam(CreateOnlineExamRequest request);

    OnlineExamDto publishOnlineExam(UUID publicId);

    StudentExamAttemptDto startExamAttempt(UUID examPublicId, Long studentId);

    StudentExamAttemptDto submitExamAnswers(UUID attemptPublicId, SubmitExamAnswersRequest request);

    List<StudentExamAttemptDto> getAttemptsForExam(UUID examPublicId);

    List<StudentExamAttemptDto> getAttemptsByStudent(Long studentId);
}
