package in.college.erp.modules.exam.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.Section;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.SectionRepository;
import in.college.erp.modules.exam.dto.CreateOnlineExamRequest;
import in.college.erp.modules.exam.dto.OnlineExamDto;
import in.college.erp.modules.exam.dto.OnlineExamOptionDto;
import in.college.erp.modules.exam.dto.OnlineExamQuestionDto;
import in.college.erp.modules.exam.dto.StudentExamAttemptDto;
import in.college.erp.modules.exam.dto.SubmitExamAnswersRequest;
import in.college.erp.modules.exam.entity.OnlineExam;
import in.college.erp.modules.exam.entity.OnlineExamOption;
import in.college.erp.modules.exam.entity.OnlineExamQuestion;
import in.college.erp.modules.exam.entity.StudentExamAnswer;
import in.college.erp.modules.exam.entity.StudentExamAttempt;
import in.college.erp.modules.exam.repository.OnlineExamOptionRepository;
import in.college.erp.modules.exam.repository.OnlineExamQuestionRepository;
import in.college.erp.modules.exam.repository.OnlineExamRepository;
import in.college.erp.modules.exam.repository.StudentExamAttemptRepository;
import in.college.erp.modules.faculty.entity.Faculty;
import in.college.erp.modules.faculty.repository.FacultyRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OnlineExamServiceImpl implements OnlineExamService {

    private final OnlineExamRepository onlineExamRepository;
    private final OnlineExamQuestionRepository questionRepository;
    private final OnlineExamOptionRepository optionRepository;
    private final StudentExamAttemptRepository attemptRepository;
    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final InstitutionIsolationService isolationService;

    @Override
    @Transactional(readOnly = true)
    public List<OnlineExamDto> getExamsByFaculty(Long facultyId) {
        Faculty faculty = facultyRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));
        isolationService.validateCurrentUserAccessToCollege(faculty.getCollege().getId());
        return onlineExamRepository.findByFacultyIdAndIsDeletedFalseOrderByStartTimeDesc(facultyId)
                .stream().map(this::mapExamToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OnlineExamDto> getAvailableExamsForStudent(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());

        List<OnlineExam> exams;
        if (student.getSection() != null) {
            exams = onlineExamRepository.findAvailableBySectionId(student.getSection().getId());
        } else if (student.getProgram() != null) {
            exams = onlineExamRepository.findAvailableByProgramId(student.getProgram().getId());
        } else {
            exams = List.of();
        }

        return exams.stream().map(exam -> mapExamToDto(exam, false)).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public OnlineExamDto getExamByPublicId(UUID publicId) {
        OnlineExam exam = onlineExamRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Online exam not found"));
        isolationService.validateCurrentUserAccessToCollege(exam.getCourse().getProgram().getDepartment().getCollege().getId());
        return mapExamToDto(exam);
    }

    @Override
    @Transactional
    public OnlineExamDto createOnlineExam(CreateOnlineExamRequest request) {
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        Faculty faculty = facultyRepository.findById(request.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));
        Long collegeId = course.getProgram().getDepartment().getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        if (!faculty.getCollege().getId().equals(collegeId)) {
            throw new IllegalArgumentException("Faculty and course must belong to the same institution");
        }

        Section section = null;
        if (request.getSectionId() != null) {
            section = sectionRepository.findById(request.getSectionId())
                    .filter(candidate -> !candidate.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Section not found"));
            if (!section.getSemester().getProgram().getId().equals(course.getProgram().getId())) {
                throw new IllegalArgumentException("Section does not belong to the course program");
            }
        }

        OnlineExam exam = OnlineExam.builder()
                .course(course)
                .section(section)
                .faculty(faculty)
                .title(request.getTitle())
                .description(request.getDescription())
                .durationMinutes(request.getDurationMinutes())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .totalMarks(request.getTotalMarks() != null ? request.getTotalMarks() : BigDecimal.valueOf(100.00))
                .passMarks(request.getPassMarks() != null ? request.getPassMarks() : BigDecimal.valueOf(40.00))
                .status("DRAFT")
                .build();

        OnlineExam saved = onlineExamRepository.save(exam);

        if (request.getQuestions() != null) {
            for (CreateOnlineExamRequest.QuestionItem qItem : request.getQuestions()) {
                OnlineExamQuestion question = OnlineExamQuestion.builder()
                        .onlineExam(saved)
                        .questionText(qItem.getQuestionText())
                        .questionType(qItem.getQuestionType() != null ? qItem.getQuestionType() : "MCQ")
                        .marks(qItem.getMarks() != null ? qItem.getMarks() : BigDecimal.valueOf(1.00))
                        .orderSeq(qItem.getOrderSeq() != null ? qItem.getOrderSeq() : 1)
                        .build();

                OnlineExamQuestion savedQ = questionRepository.save(question);

                if (qItem.getOptions() != null) {
                    for (CreateOnlineExamRequest.OptionItem optItem : qItem.getOptions()) {
                        OnlineExamOption opt = OnlineExamOption.builder()
                                .question(savedQ)
                                .optionText(optItem.getOptionText())
                                .isCorrect(Boolean.TRUE.equals(optItem.getIsCorrect()))
                                .orderSeq(optItem.getOrderSeq() != null ? optItem.getOrderSeq() : 1)
                                .build();
                        optionRepository.save(opt);
                    }
                }
            }
        }

        return mapExamToDto(onlineExamRepository.findById(saved.getId()).orElse(saved));
    }

    @Override
    @Transactional
    public OnlineExamDto publishOnlineExam(UUID publicId) {
        OnlineExam exam = onlineExamRepository.findByPublicIdAndIsDeletedFalse(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("Online exam not found"));
        isolationService.validateCurrentUserAccessToCollege(exam.getCourse().getProgram().getDepartment().getCollege().getId());
        if (!exam.getEndTime().isAfter(exam.getStartTime())) {
            throw new IllegalArgumentException("Exam end time must be after its start time");
        }
        exam.setStatus("ACTIVE");
        return mapExamToDto(onlineExamRepository.save(exam));
    }

    @Override
    @Transactional
    public StudentExamAttemptDto startExamAttempt(UUID examPublicId, Long studentId) {
        OnlineExam exam = onlineExamRepository.findByPublicIdAndIsDeletedFalse(examPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Online exam not found"));
        isolationService.validateCurrentUserAccessToCollege(exam.getCourse().getProgram().getDepartment().getCollege().getId());
        Instant now = Instant.now();
        if (!("ACTIVE".equalsIgnoreCase(exam.getStatus()) || "SCHEDULED".equalsIgnoreCase(exam.getStatus()))
                || now.isBefore(exam.getStartTime()) || !now.isBefore(exam.getEndTime())) {
            throw new IllegalStateException("This exam is not currently open for attempts");
        }
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        if (exam.getSection() != null && (student.getSection() == null
                || !exam.getSection().getId().equals(student.getSection().getId()))) {
            throw new IllegalArgumentException("Student is not enrolled in the exam section");
        }

        StudentExamAttempt attempt = attemptRepository
                .findByOnlineExamIdAndStudentIdAndIsDeletedFalse(exam.getId(), student.getId())
                .orElse(StudentExamAttempt.builder()
                        .onlineExam(exam)
                        .student(student)
                        .startedAt(Instant.now())
                        .status("IN_PROGRESS")
                        .build());

        return mapAttemptToDto(attemptRepository.save(attempt));
    }

    @Override
    @Transactional
    public StudentExamAttemptDto submitExamAnswers(UUID attemptPublicId, SubmitExamAnswersRequest request) {
        StudentExamAttempt attempt = attemptRepository.findByPublicIdAndIsDeletedFalse(attemptPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam attempt not found"));
        isolationService.validateCurrentUserAccessToCollege(attempt.getStudent().getCollege().getId());

        if (!"IN_PROGRESS".equalsIgnoreCase(attempt.getStatus()) || attempt.getSubmittedAt() != null) {
            throw new IllegalStateException("This exam attempt has already been submitted");
        }
        Instant now = Instant.now();
        Instant attemptDeadline = attempt.getStartedAt().plusSeconds(attempt.getOnlineExam().getDurationMinutes() * 60L);
        Instant examDeadline = attempt.getOnlineExam().getEndTime();
        if (now.isAfter(attemptDeadline) || now.isAfter(examDeadline)) {
            throw new IllegalStateException("The exam submission window has ended");
        }

        BigDecimal totalScore = BigDecimal.ZERO;
        List<StudentExamAnswer> answers = new ArrayList<>();

        if (request.getAnswers() != null) {
            java.util.Set<Long> answeredQuestionIds = new java.util.HashSet<>();
            for (SubmitExamAnswersRequest.AnswerItem item : request.getAnswers()) {
                OnlineExamQuestion question = questionRepository.findById(item.getQuestionId())
                        .orElseThrow(() -> new IllegalArgumentException("Question does not exist"));
                if (!question.getOnlineExam().getId().equals(attempt.getOnlineExam().getId())) {
                    throw new IllegalArgumentException("Question does not belong to this exam");
                }
                if (!answeredQuestionIds.add(question.getId())) {
                    throw new IllegalArgumentException("Each exam question can only be answered once");
                }

                OnlineExamOption option = null;
                BigDecimal awarded = BigDecimal.ZERO;

                if (item.getSelectedOptionId() != null) {
                    option = optionRepository.findById(item.getSelectedOptionId())
                            .orElseThrow(() -> new IllegalArgumentException("Selected option does not exist"));
                    if (!option.getQuestion().getId().equals(question.getId())) {
                        throw new IllegalArgumentException("Selected option does not belong to the question");
                    }
                    if (Boolean.TRUE.equals(option.getIsCorrect())) {
                        awarded = question.getMarks();
                        totalScore = totalScore.add(awarded);
                    }
                }

                StudentExamAnswer answer = StudentExamAnswer.builder()
                        .attempt(attempt)
                        .question(question)
                        .selectedOption(option)
                        .textAnswer(item.getTextAnswer())
                        .marksAwarded(awarded)
                        .build();

                answers.add(answer);
            }
        }

        attempt.getAnswers().clear();
        attempt.getAnswers().addAll(answers);
        attempt.setSubmittedAt(Instant.now());
        attempt.setScore(totalScore);
        attempt.setStatus("EVALUATED");

        return mapAttemptToDto(attemptRepository.save(attempt));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentExamAttemptDto> getAttemptsForExam(UUID examPublicId) {
        OnlineExam exam = onlineExamRepository.findByPublicIdAndIsDeletedFalse(examPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Online exam not found"));
        return attemptRepository.findByOnlineExamIdAndIsDeletedFalse(exam.getId())
                .stream().map(this::mapAttemptToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentExamAttemptDto> getAttemptsByStudent(Long studentId) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        isolationService.validateCurrentUserAccessToCollege(student.getCollege().getId());
        return attemptRepository.findByStudentIdAndIsDeletedFalse(studentId)
                .stream().map(this::mapAttemptToDto).collect(Collectors.toList());
    }

    private OnlineExamDto mapExamToDto(OnlineExam e) {
        return mapExamToDto(e, true);
    }

    private OnlineExamDto mapExamToDto(OnlineExam e, boolean includeAnswers) {
        List<OnlineExamQuestionDto> qDtos = questionRepository.findByOnlineExamIdOrderByOrderSeqAsc(e.getId())
                .stream().map(q -> {
                    List<OnlineExamOptionDto> optDtos = optionRepository.findByQuestionIdOrderByOrderSeqAsc(q.getId())
                            .stream().map(opt -> OnlineExamOptionDto.builder()
                                    .id(opt.getId())
                                    .questionId(q.getId())
                                    .optionText(opt.getOptionText())
                                    .isCorrect(includeAnswers ? opt.getIsCorrect() : null)
                                    .orderSeq(opt.getOrderSeq())
                                    .build()).collect(Collectors.toList());

                    return OnlineExamQuestionDto.builder()
                            .id(q.getId())
                            .onlineExamId(e.getId())
                            .questionText(q.getQuestionText())
                            .questionType(q.getQuestionType())
                            .marks(q.getMarks())
                            .orderSeq(q.getOrderSeq())
                            .options(optDtos)
                            .build();
                }).collect(Collectors.toList());

        return OnlineExamDto.builder()
                .id(e.getId())
                .publicId(e.getPublicId())
                .courseId(e.getCourse().getId())
                .courseCode(e.getCourse().getCode())
                .courseName(e.getCourse().getName())
                .sectionId(e.getSection() != null ? e.getSection().getId() : null)
                .sectionName(e.getSection() != null ? e.getSection().getName() : "All Cohorts")
                .facultyId(e.getFaculty().getId())
                .facultyName(e.getFaculty().getFirstName() + " " + (e.getFaculty().getLastName() != null ? e.getFaculty().getLastName() : ""))
                .title(e.getTitle())
                .description(e.getDescription())
                .durationMinutes(e.getDurationMinutes())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .totalMarks(e.getTotalMarks())
                .passMarks(e.getPassMarks())
                .status(e.getStatus())
                .questionCount(qDtos.size())
                .questions(qDtos)
                .build();
    }

    private StudentExamAttemptDto mapAttemptToDto(StudentExamAttempt a) {
        boolean passed = a.getScore() != null &&
                a.getScore().compareTo(a.getOnlineExam().getPassMarks()) >= 0;

        return StudentExamAttemptDto.builder()
                .id(a.getId())
                .publicId(a.getPublicId())
                .onlineExamId(a.getOnlineExam().getId())
                .examTitle(a.getOnlineExam().getTitle())
                .studentId(a.getStudent().getId())
                .studentName(a.getStudent().getFirstName() + " " + (a.getStudent().getLastName() != null ? a.getStudent().getLastName() : ""))
                .enrolmentNo(a.getStudent().getEnrolmentNo())
                .startedAt(a.getStartedAt())
                .submittedAt(a.getSubmittedAt())
                .score(a.getScore())
                .totalMarks(a.getOnlineExam().getTotalMarks())
                .passMarks(a.getOnlineExam().getPassMarks())
                .status(a.getStatus())
                .isPassed(passed)
                .build();
    }
}
