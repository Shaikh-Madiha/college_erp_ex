package in.college.erp.modules.exam.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.modules.academic.entity.AcademicYear;
import in.college.erp.modules.academic.entity.Course;
import in.college.erp.modules.academic.entity.Program;
import in.college.erp.modules.academic.repository.AcademicYearRepository;
import in.college.erp.modules.academic.repository.CourseRepository;
import in.college.erp.modules.academic.repository.ProgramRepository;
import in.college.erp.modules.exam.dto.BulkMarksEntryRequest;
import in.college.erp.modules.exam.dto.CourseExamDto;
import in.college.erp.modules.exam.dto.CourseGradeItemDto;
import in.college.erp.modules.exam.dto.CreateCourseExamRequest;
import in.college.erp.modules.exam.dto.CreateExamTermRequest;
import in.college.erp.modules.exam.dto.ExamStatsDto;
import in.college.erp.modules.exam.dto.ExamTermDto;
import in.college.erp.modules.exam.dto.GradingRuleDto;
import in.college.erp.modules.exam.dto.MarkEntryItem;
import in.college.erp.modules.exam.dto.ModerateMarksRequest;
import in.college.erp.modules.exam.dto.SaveGradingRulesRequest;
import in.college.erp.modules.exam.dto.StudentExamMarkDto;
import in.college.erp.modules.exam.dto.StudentGradeSheetDto;
import in.college.erp.modules.exam.dto.StudentSgpaDto;
import in.college.erp.modules.exam.entity.CourseExam;
import in.college.erp.modules.exam.entity.ExamTerm;
import in.college.erp.modules.exam.entity.GradingRule;
import in.college.erp.modules.exam.entity.StudentExamMark;
import in.college.erp.modules.exam.entity.StudentSgpaRecord;
import in.college.erp.modules.exam.repository.CourseExamRepository;
import in.college.erp.modules.exam.repository.ExamTermRepository;
import in.college.erp.modules.exam.repository.GradingRuleRepository;
import in.college.erp.modules.exam.repository.StudentExamMarkRepository;
import in.college.erp.modules.exam.repository.StudentSgpaRecordRepository;
import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.service.InstitutionIsolationService;
import in.college.erp.modules.realtime.dto.ErpChangeEvent;
import in.college.erp.modules.realtime.service.RealtimeEventService;
import in.college.erp.modules.auth.entity.User;
import in.college.erp.modules.student.entity.Student;
import in.college.erp.modules.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamServiceImpl implements ExamService {

    private final ExamTermRepository examTermRepository;
    private final CourseExamRepository courseExamRepository;
    private final StudentExamMarkRepository studentExamMarkRepository;
    private final StudentSgpaRecordRepository studentSgpaRecordRepository;
    private final GradingRuleRepository gradingRuleRepository;
    private final CollegeRepository collegeRepository;
    private final AcademicYearRepository academicYearRepository;
    private final CourseRepository courseRepository;
    private final ProgramRepository programRepository;
    private final StudentRepository studentRepository;
    private final InstitutionIsolationService isolationService;
    private final RealtimeEventService realtimeEventService;

    @Override
    @Transactional(readOnly = true)
    public List<ExamTermDto> getExamTerms(Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        List<ExamTerm> terms = examTermRepository.findByCollegeIdAndIsDeletedFalse(effectiveCollegeId);

        return terms.stream()
                .filter(t -> !t.isDeleted())
                .map(this::toExamTermDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ExamTermDto createExamTerm(CreateExamTermRequest request) {
        College college = collegeRepository.findByIdAndIsDeletedFalse(request.getCollegeId())
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", request.getCollegeId()));
        AcademicYear academicYear = academicYearRepository.findByIdAndIsDeletedFalse(request.getAcademicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "id", request.getAcademicYearId()));
        isolationService.validateCurrentUserAccessToCollege(college.getId());
        if (academicYear.getCollege() != null && !academicYear.getCollege().getId().equals(college.getId())) {
            throw new IllegalArgumentException("Academic year does not belong to the selected institution");
        }

        ExamTerm term = ExamTerm.builder()
                .college(college)
                .academicYear(academicYear)
                .name(request.getName())
                .termType(request.getTermType())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .status("SCHEDULED")
                .build();

        term = examTermRepository.save(term);
        log.info("Created exam term: {}", term.getName());
        return toExamTermDto(term);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseExamDto> getCourseExams(Long examTermId) {
        ExamTerm term = examTermRepository.findById(examTermId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamTerm", "id", examTermId));
        isolationService.validateCurrentUserAccessToCollege(term.getCollege().getId());
        return courseExamRepository.findByExamTermIdAndIsDeletedFalse(examTermId).stream()
                .map(this::toCourseExamDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CourseExamDto createCourseExam(CreateCourseExamRequest request) {
        ExamTerm term = examTermRepository.findById(request.getExamTermId())
                .orElseThrow(() -> new ResourceNotFoundException("ExamTerm", "id", request.getExamTermId()));
        Course course = courseRepository.findByIdAndIsDeletedFalse(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", "id", request.getCourseId()));
        Long courseCollegeId = course.getDepartment().getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(term.getCollege().getId());
        if (!term.getCollege().getId().equals(courseCollegeId)) {
            throw new IllegalArgumentException("Course and exam term must belong to the same institution");
        }
        isolationService.validateCurrentUserAccessToDepartment(course.getDepartment().getId());
        isolationService.assertFacultyAssignedToCourseSection(course.getId(), null);

        CourseExam ce = CourseExam.builder()
                .examTerm(term)
                .course(course)
                .maxMarks(request.getMaxMarks())
                .passingMarks(request.getPassingMarks())
                .examDate(request.getExamDate())
                .weightage(request.getWeightage())
                .isNonGraded(Boolean.TRUE.equals(request.getIsNonGraded()))
                .resultStatus("DRAFT")
                .isLocked(false)
                .build();

        ce = courseExamRepository.save(ce);
        log.info("Created course exam for course {} in term {}", course.getCode(), term.getName());
        realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                .entityType("EXAM")
                .action("CREATED")
                .entityId(ce.getId())
                .entityPublicId(ce.getPublicId())
                .tenantId(term.getCollege().getTenantId())
                .collegeId(term.getCollege().getId())
                .departmentId(course.getDepartment().getId())
                .courseId(course.getId())
                .actorUsername(isolationService.getCurrentUsername())
                .summary("Exam scheduled: " + course.getCode())
                .build());
        return toCourseExamDto(ce);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentExamMarkDto> getMarksByCourseExam(Long courseExamId) {
        CourseExam courseExam = courseExamRepository.findById(courseExamId)
                .orElseThrow(() -> new ResourceNotFoundException("CourseExam", "id", courseExamId));
        isolationService.validateCurrentUserAccessToCollege(courseExam.getExamTerm().getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(courseExam.getCourse().getDepartment().getId());
        isolationService.assertFacultyAssignedToCourseSection(courseExam.getCourse().getId(), null);
        return studentExamMarkRepository.findByCourseExamIdAndIsDeletedFalse(courseExamId).stream()
                .map(this::toStudentExamMarkDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<StudentExamMarkDto> recordBulkMarks(BulkMarksEntryRequest request) {
        CourseExam courseExam = courseExamRepository.findById(request.getCourseExamId())
                .orElseThrow(() -> new ResourceNotFoundException("CourseExam", "id", request.getCourseExamId()));
        Long courseCollegeId = courseExam.getExamTerm().getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(courseCollegeId);
        isolationService.validateCurrentUserAccessToDepartment(courseExam.getCourse().getDepartment().getId());
        isolationService.assertFacultyAssignedToCourseSection(courseExam.getCourse().getId(), null);

        if (Boolean.TRUE.equals(courseExam.getIsLocked())) {
            throw new IllegalStateException("Exam marks are locked (" + courseExam.getResultStatus() + ") and cannot be modified");
        }

        List<StudentExamMarkDto> resultList = new ArrayList<>();

        for (MarkEntryItem item : request.getEntries()) {
            Student student = studentRepository.findByIdAndIsDeletedFalse(item.getStudentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student", "id", item.getStudentId()));
            if (student.getCollege() == null || !courseCollegeId.equals(student.getCollege().getId())) {
                throw new IllegalArgumentException("Student and course exam must belong to the same institution");
            }

            BigDecimal marks = item.getMarksObtained() != null ? item.getMarksObtained() : BigDecimal.ZERO;
            boolean isAbsent = Boolean.TRUE.equals(item.getIsAbsent());

            if (!isAbsent && marks.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Marks obtained cannot be negative");
            }
            if (!isAbsent && marks.compareTo(BigDecimal.valueOf(courseExam.getMaxMarks())) > 0) {
                throw new IllegalArgumentException(String.format("Marks obtained (%.2f) cannot exceed max marks (%d)",
                        marks.doubleValue(), courseExam.getMaxMarks()));
            }

            BigDecimal moderatedMarks = item.getModeratedMarks();
            if (moderatedMarks != null && (moderatedMarks.compareTo(BigDecimal.ZERO) < 0
                    || moderatedMarks.compareTo(BigDecimal.valueOf(courseExam.getMaxMarks())) > 0)) {
                throw new IllegalArgumentException("Moderated marks must be between zero and the exam maximum");
            }

            GradeResult gr = evaluateGrade(
                    courseCollegeId,
                    moderatedMarks != null ? moderatedMarks : marks,
                    isAbsent,
                    courseExam.getMaxMarks(),
                    Boolean.TRUE.equals(courseExam.getIsNonGraded()),
                    courseExam.getPassingMarks()
            );

            Optional<StudentExamMark> existingOpt = studentExamMarkRepository
                    .findByCourseExamIdAndStudentIdAndIsDeletedFalse(courseExam.getId(), student.getId());

            StudentExamMark mark;
            if (existingOpt.isPresent()) {
                mark = existingOpt.get();
                mark.setMarksObtained(marks);
                mark.setIsAbsent(isAbsent);
                mark.setModeratedMarks(moderatedMarks);
                mark.setGradePoint(gr.gradePoint);
                mark.setGradeLetter(gr.gradeLetter);
                mark.setRemarks(item.getRemarks());
            } else {
                mark = StudentExamMark.builder()
                        .courseExam(courseExam)
                        .student(student)
                        .marksObtained(marks)
                        .isAbsent(isAbsent)
                        .moderatedMarks(moderatedMarks)
                        .gradePoint(gr.gradePoint)
                        .gradeLetter(gr.gradeLetter)
                        .remarks(item.getRemarks())
                        .build();
            }

            mark = studentExamMarkRepository.save(mark);
            resultList.add(toStudentExamMarkDto(mark));
        }

        log.info("Saved {} exam marks for Course Exam ID {}", resultList.size(), courseExam.getId());
        Long examDeptId = courseExam.getCourse().getDepartment().getId();
        String actor = isolationService.getCurrentUsername();
        for (StudentExamMarkDto m : resultList) {
            Student st = studentRepository.findByIdAndIsDeletedFalse(m.getStudentId()).orElse(null);
            realtimeEventService.publishAfterCommit(ErpChangeEvent.builder()
                    .entityType("MARKS")
                    .action("UPDATED")
                    .entityId(courseExam.getId())
                    .entityPublicId(courseExam.getPublicId())
                    .tenantId(courseExam.getExamTerm().getCollege().getTenantId())
                    .collegeId(courseCollegeId)
                    .departmentId(examDeptId)
                    .courseId(courseExam.getCourse().getId())
                    .studentUserId(st != null && st.getUser() != null ? st.getUser().getId() : null)
                    .actorUsername(actor)
                    .summary("Marks updated: " + courseExam.getCourse().getCode())
                    .build());
        }
        return resultList;
    }

    @Override
    @Transactional
    public List<StudentSgpaDto> calculateCohortSgpa(Long programId, Long academicYearId, Integer semesterNumber) {
        Program program = programRepository.findByIdAndIsDeletedFalse(programId)
                .orElseThrow(() -> new ResourceNotFoundException("Program", "id", programId));
        Long collegeId = program.getDepartment().getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(collegeId);
        AcademicYear academicYear = academicYearRepository.findByIdAndIsDeletedFalse(academicYearId)
                .orElseThrow(() -> new ResourceNotFoundException("AcademicYear", "id", academicYearId));
        if (academicYear.getCollege() != null && !collegeId.equals(academicYear.getCollege().getId())) {
            throw new IllegalArgumentException("Academic year does not belong to the selected institution");
        }

        List<Student> students = studentRepository.findByProgramIdAndCurrentSemesterAndIsDeletedFalse(programId, semesterNumber);
        List<StudentSgpaDto> results = new ArrayList<>();

        for (Student student : students) {
            List<StudentExamMark> marks = studentExamMarkRepository.findByStudentIdAndIsDeletedFalse(student.getId()).stream()
                    .filter(m -> m.getCourseExam().getCourse().getSemesterNumber() == semesterNumber)
                    .collect(Collectors.toList());

            int totalCredits = 0;
            int earnedCredits = 0;
            double weightedGradePoints = 0.0;
            boolean allNonGradedPassed = true;

            for (StudentExamMark mark : marks) {
                CourseExam ce = mark.getCourseExam();
                Course course = ce.getCourse();
                boolean nonGraded = Boolean.TRUE.equals(ce.getIsNonGraded());
                GradeResult effectiveGrade = evaluateGrade(
                        collegeId,
                        mark.getModeratedMarks() != null ? mark.getModeratedMarks() : mark.getMarksObtained(),
                        Boolean.TRUE.equals(mark.getIsAbsent()),
                        ce.getMaxMarks(),
                        nonGraded,
                        ce.getPassingMarks()
                );
                mark.setGradePoint(effectiveGrade.gradePoint());
                mark.setGradeLetter(effectiveGrade.gradeLetter());
                if (nonGraded) {
                    if (!effectiveGrade.passing()) {
                        allNonGradedPassed = false;
                    }
                    continue;
                }
                int credits = course.getCredits();
                totalCredits += credits;
                weightedGradePoints += (credits * effectiveGrade.gradePoint());
                if (effectiveGrade.passing()) {
                    earnedCredits += credits;
                }
            }

            BigDecimal sgpa = BigDecimal.ZERO;
            if (totalCredits > 0) {
                sgpa = BigDecimal.valueOf(weightedGradePoints / totalCredits).setScale(2, RoundingMode.HALF_UP);
            }

            String status = (allNonGradedPassed && earnedCredits == totalCredits && (totalCredits > 0 || !marks.isEmpty())) ? "PASS" : "FAIL";

            BigDecimal cumulativeWeightedPoints = BigDecimal.ZERO;
            int cumulativeCredits = 0;
            for (StudentSgpaRecord previous : studentSgpaRecordRepository
                    .findByStudentIdAndIsDeletedFalseOrderBySemesterNumberAsc(student.getId())) {
                if (!previous.getSemesterNumber().equals(semesterNumber)) {
                    cumulativeWeightedPoints = cumulativeWeightedPoints.add(
                            previous.getSgpa().multiply(BigDecimal.valueOf(previous.getTotalCredits())));
                    cumulativeCredits += previous.getTotalCredits();
                }
            }
            cumulativeWeightedPoints = cumulativeWeightedPoints.add(sgpa.multiply(BigDecimal.valueOf(totalCredits)));
            cumulativeCredits += totalCredits;
            BigDecimal cgpa = cumulativeCredits > 0
                    ? cumulativeWeightedPoints.divide(BigDecimal.valueOf(cumulativeCredits), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            Optional<StudentSgpaRecord> existingOpt = studentSgpaRecordRepository
                    .findByStudentIdAndSemesterNumberAndIsDeletedFalse(student.getId(), semesterNumber);

            StudentSgpaRecord record;
            if (existingOpt.isPresent()) {
                record = existingOpt.get();
                record.setTotalCredits(totalCredits);
                record.setEarnedCredits(earnedCredits);
                record.setSgpa(sgpa);
                record.setCgpa(cgpa);
                record.setStatus(status);
            } else {
                record = StudentSgpaRecord.builder()
                        .student(student)
                        .program(program)
                        .academicYear(academicYear)
                        .semesterNumber(semesterNumber)
                        .totalCredits(totalCredits)
                        .earnedCredits(earnedCredits)
                        .sgpa(sgpa)
                        .cgpa(cgpa)
                        .status(status)
                        .build();
            }

            record = studentSgpaRecordRepository.save(record);
            results.add(toStudentSgpaDto(record));
        }

        log.info("Evaluated SGPA for {} students in Program {} Sem {}", results.size(), program.getCode(), semesterNumber);
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentGradeSheetDto getStudentGradeSheet(Long studentId, Integer semesterNumber) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", studentId));
        Long collegeId = student.getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(collegeId);

        int targetSem = (semesterNumber != null) ? semesterNumber : student.getCurrentSemester();
        boolean isStudentCaller = isCurrentUserStudent();

        List<StudentExamMark> marks = studentExamMarkRepository.findByStudentIdAndIsDeletedFalse(studentId).stream()
                .filter(m -> m.getCourseExam().getCourse().getSemesterNumber() == targetSem)
                .filter(m -> !isStudentCaller || "PUBLISHED".equalsIgnoreCase(m.getCourseExam().getResultStatus()))
                .collect(Collectors.toList());

        List<CourseGradeItemDto> courseGrades = new ArrayList<>();
        int totalCredits = 0;
        int earnedCredits = 0;
        double weightedPoints = 0.0;
        boolean allNonGradedPassed = true;

        for (StudentExamMark m : marks) {
            CourseExam ce = m.getCourseExam();
            Course c = ce.getCourse();
            int cred = c.getCredits();
            boolean nonGraded = Boolean.TRUE.equals(ce.getIsNonGraded());
            BigDecimal effectiveMarks = m.getModeratedMarks() != null ? m.getModeratedMarks() : m.getMarksObtained();
            GradeResult effectiveGrade = evaluateGrade(
                    collegeId,
                    effectiveMarks,
                    Boolean.TRUE.equals(m.getIsAbsent()),
                    ce.getMaxMarks(),
                    nonGraded,
                    ce.getPassingMarks()
            );
            int cp = nonGraded ? 0 : cred * effectiveGrade.gradePoint();
            if (nonGraded) {
                if (!effectiveGrade.passing()) {
                    allNonGradedPassed = false;
                }
            } else {
                totalCredits += cred;
                weightedPoints += cp;
                if (effectiveGrade.passing()) {
                    earnedCredits += cred;
                }
            }

            courseGrades.add(CourseGradeItemDto.builder()
                    .courseCode(c.getCode())
                    .courseName(c.getName())
                    .credits(cred)
                    .maxMarks(ce.getMaxMarks())
                    .marksObtained(effectiveMarks)
                    .gradePoint(effectiveGrade.gradePoint())
                    .gradeLetter(effectiveGrade.gradeLetter())
                    .creditPoints(cp)
                    .isNonGraded(nonGraded)
                    .resultStatus(ce.getResultStatus())
                    .result(effectiveGrade.passing() ? "PASS" : "FAIL")
                    .build());
        }

        BigDecimal sgpa = totalCredits > 0
                ? BigDecimal.valueOf(weightedPoints / totalCredits).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Optional<StudentSgpaRecord> sgpaRecord = studentSgpaRecordRepository
                .findByStudentIdAndSemesterNumberAndIsDeletedFalse(studentId, targetSem);
        BigDecimal cumulativeWeightedPoints = BigDecimal.ZERO;
        int cumulativeCredits = 0;
        for (StudentSgpaRecord previous : studentSgpaRecordRepository
                .findByStudentIdAndIsDeletedFalseOrderBySemesterNumberAsc(studentId)) {
            if (previous.getSemesterNumber() < targetSem) {
                cumulativeWeightedPoints = cumulativeWeightedPoints.add(
                        previous.getSgpa().multiply(BigDecimal.valueOf(previous.getTotalCredits())));
                cumulativeCredits += previous.getTotalCredits();
            }
        }
        cumulativeWeightedPoints = cumulativeWeightedPoints.add(sgpa.multiply(BigDecimal.valueOf(totalCredits)));
        cumulativeCredits += totalCredits;
        BigDecimal cgpa = cumulativeCredits > 0
                ? cumulativeWeightedPoints.divide(BigDecimal.valueOf(cumulativeCredits), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        String overallResult = marks.isEmpty()
                ? "PENDING"
                : (allNonGradedPassed && earnedCredits == totalCredits && (totalCredits > 0 || !marks.isEmpty()))
                ? "PASS"
                : "FAIL";

        return StudentGradeSheetDto.builder()
                .studentId(student.getId())
                .studentName(student.getFirstName() + (student.getLastName() != null ? " " + student.getLastName() : ""))
                .enrolmentNo(student.getEnrolmentNo())
                .rollNumber(student.getRollNumber())
                .programName(student.getProgram() != null ? student.getProgram().getName() : "")
                .semesterNumber(targetSem)
                .academicYear(student.getAcademicYear() != null ? student.getAcademicYear().getYearName() : "")
                .courses(courseGrades)
                .totalCredits(totalCredits)
                .earnedCredits(earnedCredits)
                .sgpa(sgpaRecord.map(StudentSgpaRecord::getSgpa).orElse(sgpa))
                .cgpa(cgpa)
                .overallResult(overallResult)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ExamStatsDto getExamStats(Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        long termsCount = effectiveCollegeId == null
                ? examTermRepository.countByIsDeletedFalse()
                : examTermRepository.countByCollegeIdAndIsDeletedFalse(effectiveCollegeId);
        long courseExamsCount = effectiveCollegeId == null
                ? courseExamRepository.countByIsDeletedFalse()
                : courseExamRepository.countByExamTerm_College_IdAndIsDeletedFalse(effectiveCollegeId);
        long marksCount = studentExamMarkRepository.countActiveMarksByCollege(effectiveCollegeId);
        List<StudentSgpaRecord> records = effectiveCollegeId == null
                ? studentSgpaRecordRepository.findByIsDeletedFalse()
                : studentSgpaRecordRepository.findByStudent_College_IdAndIsDeletedFalse(effectiveCollegeId);

        double avgSgpa = 0.0;
        long passCount = 0;
        if (!records.isEmpty()) {
            double sum = 0.0;
            for (StudentSgpaRecord r : records) {
                sum += r.getSgpa().doubleValue();
                if ("PASS".equalsIgnoreCase(r.getStatus())) {
                    passCount++;
                }
            }
            avgSgpa = sum / records.size();
        }

        double passRate = records.isEmpty() ? 0.0 : ((double) passCount / records.size()) * 100.0;

        return ExamStatsDto.builder()
                .totalExamTerms(termsCount)
                .totalCourseExams(courseExamsCount)
                .totalMarksRecorded(marksCount)
                .totalSgpaEvaluated(records.size())
                .averageSgpa(BigDecimal.valueOf(avgSgpa).setScale(2, RoundingMode.HALF_UP))
                .overallPassPercentage(Math.round(passRate * 100.0) / 100.0)
                .build();
    }

    @Override
    @Transactional
    public CourseExamDto submitCourseExamMarks(Long courseExamId) {
        CourseExam ce = loadAccessibleCourseExam(courseExamId);
        if (Boolean.TRUE.equals(ce.getIsLocked())) {
            throw new IllegalStateException("Exam is locked and cannot be re-submitted");
        }
        ce.setResultStatus("SUBMITTED");
        ce.setSubmittedBy(currentActor());
        ce.setSubmittedAt(Instant.now());
        return toCourseExamDto(courseExamRepository.save(ce));
    }

    @Override
    @Transactional
    public CourseExamDto moderateCourseExamMarks(Long courseExamId, ModerateMarksRequest request) {
        CourseExam ce = loadAccessibleCourseExam(courseExamId);
        Long collegeId = ce.getExamTerm().getCollege().getId();
        if (Boolean.TRUE.equals(ce.getIsLocked())) {
            throw new IllegalStateException("Exam is already approved/published and locked");
        }
        if (request != null && request.getAdjustments() != null) {
            for (MarkEntryItem adj : request.getAdjustments()) {
                StudentExamMark mark = studentExamMarkRepository
                        .findByCourseExamIdAndStudentIdAndIsDeletedFalse(courseExamId, adj.getStudentId())
                        .orElseThrow(() -> new ResourceNotFoundException("StudentExamMark", "studentId", adj.getStudentId()));
                BigDecimal mod = adj.getModeratedMarks();
                if (mod != null && (mod.compareTo(BigDecimal.ZERO) < 0 || mod.compareTo(BigDecimal.valueOf(ce.getMaxMarks())) > 0)) {
                    throw new IllegalArgumentException("Moderated marks must be between 0 and " + ce.getMaxMarks());
                }
                mark.setModeratedMarks(mod);
                if (adj.getRemarks() != null) {
                    mark.setRemarks(adj.getRemarks());
                } else if (request.getRemarks() != null) {
                    mark.setRemarks(request.getRemarks());
                }
                GradeResult gr = evaluateGrade(
                        collegeId,
                        mod != null ? mod : mark.getMarksObtained(),
                        Boolean.TRUE.equals(mark.getIsAbsent()),
                        ce.getMaxMarks(),
                        Boolean.TRUE.equals(ce.getIsNonGraded()),
                        ce.getPassingMarks()
                );
                mark.setGradePoint(gr.gradePoint());
                mark.setGradeLetter(gr.gradeLetter());
                studentExamMarkRepository.save(mark);
            }
        }
        ce.setResultStatus("MODERATED");
        ce.setModeratedBy(currentActor());
        ce.setModeratedAt(Instant.now());
        return toCourseExamDto(courseExamRepository.save(ce));
    }

    @Override
    @Transactional
    public CourseExamDto approveCourseExamMarks(Long courseExamId) {
        CourseExam ce = loadAccessibleCourseExam(courseExamId);
        if (!List.of("SUBMITTED", "MODERATED", "DRAFT").contains(ce.getResultStatus())) {
            throw new IllegalStateException("Cannot approve exam from status " + ce.getResultStatus());
        }
        ce.setResultStatus("APPROVED");
        ce.setIsLocked(true);
        ce.setApprovedBy(currentActor());
        ce.setApprovedAt(Instant.now());
        return toCourseExamDto(courseExamRepository.save(ce));
    }

    @Override
    @Transactional
    public CourseExamDto publishCourseExamResults(Long courseExamId) {
        CourseExam ce = loadAccessibleCourseExam(courseExamId);
        if (!List.of("DRAFT", "SUBMITTED", "MODERATED", "APPROVED", "PUBLISHED").contains(ce.getResultStatus().toUpperCase())) {
            throw new IllegalStateException("Cannot publish exam from status " + ce.getResultStatus());
        }
        String actor = currentActor();
        Instant now = Instant.now();
        if (!"APPROVED".equalsIgnoreCase(ce.getResultStatus()) && !"PUBLISHED".equalsIgnoreCase(ce.getResultStatus())) {
            ce.setApprovedBy(actor);
            ce.setApprovedAt(now);
        }
        ce.setResultStatus("PUBLISHED");
        ce.setIsLocked(true);
        ce.setPublishedBy(actor);
        ce.setPublishedAt(now);
        CourseExam saved = courseExamRepository.save(ce);

        // Automatically recompute SGPA/CGPA for affected students in this exam's semester
        int semesterNumber = saved.getCourse().getSemesterNumber();
        Long collegeId = saved.getExamTerm().getCollege().getId();
        AcademicYear academicYear = saved.getExamTerm().getAcademicYear();
        List<StudentExamMark> examMarks = studentExamMarkRepository.findByCourseExamIdAndIsDeletedFalse(saved.getId());
        for (StudentExamMark m : examMarks) {
            Student student = m.getStudent();
            if (student == null || student.getProgram() == null) continue;
            List<StudentExamMark> semMarks = studentExamMarkRepository.findByStudentIdAndIsDeletedFalse(student.getId()).stream()
                    .filter(sm -> sm.getCourseExam().getCourse().getSemesterNumber() == semesterNumber)
                    .filter(sm -> "PUBLISHED".equalsIgnoreCase(sm.getCourseExam().getResultStatus()))
                    .toList();
            if (semMarks.isEmpty()) continue;

            int totalCredits = 0;
            int earnedCredits = 0;
            double weightedPoints = 0.0;
            boolean allNonGradedPassed = true;
            for (StudentExamMark sm : semMarks) {
                CourseExam sce = sm.getCourseExam();
                boolean nonGraded = Boolean.TRUE.equals(sce.getIsNonGraded());
                GradeResult gr = evaluateGrade(
                        collegeId,
                        sm.getModeratedMarks() != null ? sm.getModeratedMarks() : sm.getMarksObtained(),
                        Boolean.TRUE.equals(sm.getIsAbsent()),
                        sce.getMaxMarks(),
                        nonGraded,
                        sce.getPassingMarks()
                );
                if (nonGraded) {
                    if (!gr.passing()) allNonGradedPassed = false;
                } else {
                    int credits = sce.getCourse().getCredits();
                    totalCredits += credits;
                    weightedPoints += credits * gr.gradePoint();
                    if (gr.passing()) earnedCredits += credits;
                }
            }

            BigDecimal sgpa = totalCredits > 0
                    ? BigDecimal.valueOf(weightedPoints / totalCredits).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            String status = (allNonGradedPassed && earnedCredits == totalCredits) ? "PASS" : "FAIL";

            BigDecimal cumWeighted = BigDecimal.ZERO;
            int cumCredits = 0;
            for (StudentSgpaRecord prev : studentSgpaRecordRepository
                    .findByStudentIdAndIsDeletedFalseOrderBySemesterNumberAsc(student.getId())) {
                if (!prev.getSemesterNumber().equals(semesterNumber)) {
                    cumWeighted = cumWeighted.add(prev.getSgpa().multiply(BigDecimal.valueOf(prev.getTotalCredits())));
                    cumCredits += prev.getTotalCredits();
                }
            }
            cumWeighted = cumWeighted.add(sgpa.multiply(BigDecimal.valueOf(totalCredits)));
            cumCredits += totalCredits;
            BigDecimal cgpa = cumCredits > 0
                    ? cumWeighted.divide(BigDecimal.valueOf(cumCredits), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            Optional<StudentSgpaRecord> existing = studentSgpaRecordRepository
                    .findByStudentIdAndSemesterNumberAndIsDeletedFalse(student.getId(), semesterNumber);
            StudentSgpaRecord record = existing.orElseGet(() -> StudentSgpaRecord.builder()
                    .student(student)
                    .program(student.getProgram())
                    .academicYear(academicYear != null ? academicYear : student.getAcademicYear())
                    .semesterNumber(semesterNumber)
                    .build());
            record.setTotalCredits(totalCredits);
            record.setEarnedCredits(earnedCredits);
            record.setSgpa(sgpa);
            record.setCgpa(cgpa);
            record.setStatus(status);
            studentSgpaRecordRepository.save(record);
        }

        return toCourseExamDto(saved);
    }

    @Override
    @Transactional
    public CourseExamDto reopenCourseExamMarks(Long courseExamId) {
        CourseExam ce = loadAccessibleCourseExam(courseExamId);
        ce.setResultStatus("DRAFT");
        ce.setIsLocked(false);
        return toCourseExamDto(courseExamRepository.save(ce));
    }

    @Override
    @Transactional(readOnly = true)
    public List<GradingRuleDto> getGradingRules(Long collegeId) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(collegeId);
        List<GradingRule> rules = gradingRuleRepository.findByCollegeIdAndIsDeletedFalseOrderByMinPercentageDesc(effectiveCollegeId);
        if (rules.isEmpty()) {
            return defaultGradingRules(effectiveCollegeId);
        }
        return rules.stream().map(this::toGradingRuleDto).toList();
    }

    @Override
    @Transactional
    public List<GradingRuleDto> saveGradingRules(SaveGradingRulesRequest request) {
        Long effectiveCollegeId = isolationService.resolveEffectiveCollegeId(request.getCollegeId());
        College college = collegeRepository.findByIdAndIsDeletedFalse(effectiveCollegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", effectiveCollegeId));

        List<GradingRule> existing = gradingRuleRepository.findByCollegeIdAndIsDeletedFalseOrderByMinPercentageDesc(effectiveCollegeId);
        for (GradingRule oldRule : existing) {
            oldRule.setDeleted(true);
            gradingRuleRepository.save(oldRule);
        }

        List<GradingRule> saved = new ArrayList<>();
        for (GradingRuleDto dto : request.getRules()) {
            GradingRule rule = GradingRule.builder()
                    .college(college)
                    .minPercentage(dto.getMinPercentage())
                    .gradeLetter(dto.getGradeLetter().trim().toUpperCase())
                    .gradePoint(dto.getGradePoint())
                    .isPassing(Boolean.TRUE.equals(dto.getIsPassing()))
                    .description(dto.getDescription())
                    .build();
            rule.setTenantId(college.getTenantId());
            saved.add(gradingRuleRepository.save(rule));
        }

        return saved.stream()
                .sorted(Comparator.comparing(GradingRule::getMinPercentage).reversed())
                .map(this::toGradingRuleDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseExamDto> getStudentExamSchedule(Long studentId) {
        Student student = studentRepository.findByIdAndIsDeletedFalse(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", studentId));
        Long collegeId = student.getCollege().getId();
        isolationService.validateCurrentUserAccessToCollege(collegeId);

        return courseExamRepository.findByExamTerm_College_IdAndIsDeletedFalseOrderByExamDateAsc(collegeId).stream()
                .filter(ce -> ce.getCourse() != null && ce.getCourse().getSemesterNumber() == student.getCurrentSemester())
                .map(this::toCourseExamDto)
                .toList();
    }

    private CourseExam loadAccessibleCourseExam(Long courseExamId) {
        CourseExam ce = courseExamRepository.findById(courseExamId)
                .filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("CourseExam", "id", courseExamId));
        isolationService.validateCurrentUserAccessToCollege(ce.getExamTerm().getCollege().getId());
        isolationService.validateCurrentUserAccessToDepartment(ce.getCourse().getDepartment().getId());
        isolationService.assertFacultyAssignedToCourseSection(ce.getCourse().getId(), null);
        return ce;
    }

    private String currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getName() != null ? auth.getName() : "system";
    }

    private boolean isCurrentUserStudent() {
        User currentUser = isolationService.getCurrentUser();
        return currentUser != null && isolationService.isStudentOnly(currentUser);
    }

    // Configurable college grading rules with UGC 10-Point fallback
    private record GradeResult(int gradePoint, String gradeLetter, boolean passing) {}

    private GradeResult evaluateGrade(
            Long collegeId,
            BigDecimal marks,
            boolean isAbsent,
            int maxMarks,
            boolean isNonGraded,
            int passingMarks
    ) {
        if (isAbsent || marks == null) {
            return new GradeResult(0, "AB", false);
        }
        if (isNonGraded) {
            boolean passed = marks.doubleValue() >= passingMarks;
            return new GradeResult(0, passed ? "P" : "NP", passed);
        }
        double percentage = maxMarks > 0 ? (marks.doubleValue() / maxMarks) * 100.0 : 0.0;
        List<GradingRule> customRules = collegeId == null
                ? List.of()
                : gradingRuleRepository.findByCollegeIdAndIsDeletedFalseOrderByMinPercentageDesc(collegeId);
        if (!customRules.isEmpty()) {
            for (GradingRule rule : customRules) {
                if (percentage >= rule.getMinPercentage().doubleValue()) {
                    return new GradeResult(rule.getGradePoint(), rule.getGradeLetter(), Boolean.TRUE.equals(rule.getIsPassing()));
                }
            }
            return new GradeResult(0, "F", false);
        }
        if (percentage >= 90.0) return new GradeResult(10, "O", true);
        if (percentage >= 80.0) return new GradeResult(9, "A+", true);
        if (percentage >= 70.0) return new GradeResult(8, "A", true);
        if (percentage >= 60.0) return new GradeResult(7, "B+", true);
        if (percentage >= 50.0) return new GradeResult(6, "B", true);
        if (percentage >= 40.0) return new GradeResult(5, "C", true);
        return new GradeResult(0, "F", false);
    }

    private List<GradingRuleDto> defaultGradingRules(Long collegeId) {
        return List.of(
                GradingRuleDto.builder().collegeId(collegeId).minPercentage(BigDecimal.valueOf(90)).gradeLetter("O").gradePoint(10).isPassing(true).description("Outstanding").build(),
                GradingRuleDto.builder().collegeId(collegeId).minPercentage(BigDecimal.valueOf(80)).gradeLetter("A+").gradePoint(9).isPassing(true).description("Excellent").build(),
                GradingRuleDto.builder().collegeId(collegeId).minPercentage(BigDecimal.valueOf(70)).gradeLetter("A").gradePoint(8).isPassing(true).description("Very Good").build(),
                GradingRuleDto.builder().collegeId(collegeId).minPercentage(BigDecimal.valueOf(60)).gradeLetter("B+").gradePoint(7).isPassing(true).description("Good").build(),
                GradingRuleDto.builder().collegeId(collegeId).minPercentage(BigDecimal.valueOf(50)).gradeLetter("B").gradePoint(6).isPassing(true).description("Above Average").build(),
                GradingRuleDto.builder().collegeId(collegeId).minPercentage(BigDecimal.valueOf(40)).gradeLetter("C").gradePoint(5).isPassing(true).description("Pass").build(),
                GradingRuleDto.builder().collegeId(collegeId).minPercentage(BigDecimal.ZERO).gradeLetter("F").gradePoint(0).isPassing(false).description("Fail").build()
        );
    }

    private GradingRuleDto toGradingRuleDto(GradingRule r) {
        return GradingRuleDto.builder()
                .id(r.getId())
                .publicId(r.getPublicId())
                .collegeId(r.getCollege().getId())
                .minPercentage(r.getMinPercentage())
                .gradeLetter(r.getGradeLetter())
                .gradePoint(r.getGradePoint())
                .isPassing(r.getIsPassing())
                .description(r.getDescription())
                .build();
    }

    private ExamTermDto toExamTermDto(ExamTerm t) {
        return ExamTermDto.builder()
                .id(t.getId())
                .publicId(t.getPublicId())
                .collegeId(t.getCollege().getId())
                .collegeName(t.getCollege().getName())
                .academicYearId(t.getAcademicYear().getId())
                .academicYearName(t.getAcademicYear().getYearName())
                .name(t.getName())
                .termType(t.getTermType())
                .startDate(t.getStartDate())
                .endDate(t.getEndDate())
                .status(t.getStatus())
                .build();
    }

    private CourseExamDto toCourseExamDto(CourseExam ce) {
        Course c = ce.getCourse();
        return CourseExamDto.builder()
                .id(ce.getId())
                .publicId(ce.getPublicId())
                .examTermId(ce.getExamTerm().getId())
                .examTermName(ce.getExamTerm().getName())
                .courseId(c.getId())
                .courseCode(c.getCode())
                .courseName(c.getName())
                .credits(c.getCredits())
                .semesterNumber(c.getSemesterNumber())
                .maxMarks(ce.getMaxMarks())
                .passingMarks(ce.getPassingMarks())
                .examDate(ce.getExamDate())
                .weightage(ce.getWeightage())
                .resultStatus(ce.getResultStatus())
                .isLocked(ce.getIsLocked())
                .isNonGraded(ce.getIsNonGraded())
                .submittedAt(ce.getSubmittedAt())
                .moderatedAt(ce.getModeratedAt())
                .approvedAt(ce.getApprovedAt())
                .publishedAt(ce.getPublishedAt())
                .build();
    }

    private StudentExamMarkDto toStudentExamMarkDto(StudentExamMark m) {
        Student s = m.getStudent();
        String sName = s != null ? s.getFirstName() + (s.getLastName() != null ? " " + s.getLastName() : "") : "";
        return StudentExamMarkDto.builder()
                .id(m.getId())
                .publicId(m.getPublicId())
                .courseExamId(m.getCourseExam().getId())
                .studentId(s != null ? s.getId() : null)
                .studentEnrolmentNo(s != null ? s.getEnrolmentNo() : null)
                .studentRollNumber(s != null ? s.getRollNumber() : null)
                .studentName(sName)
                .marksObtained(m.getMarksObtained())
                .isAbsent(m.getIsAbsent())
                .moderatedMarks(m.getModeratedMarks())
                .gradePoint(m.getGradePoint())
                .gradeLetter(m.getGradeLetter())
                .remarks(m.getRemarks())
                .build();
    }

    private StudentSgpaDto toStudentSgpaDto(StudentSgpaRecord r) {
        Student s = r.getStudent();
        String sName = s != null ? s.getFirstName() + (s.getLastName() != null ? " " + s.getLastName() : "") : "";
        return StudentSgpaDto.builder()
                .id(r.getId())
                .publicId(r.getPublicId())
                .studentId(s != null ? s.getId() : null)
                .studentName(sName)
                .enrolmentNo(s != null ? s.getEnrolmentNo() : null)
                .programId(r.getProgram().getId())
                .programName(r.getProgram().getName())
                .academicYearId(r.getAcademicYear().getId())
                .academicYearName(r.getAcademicYear().getYearName())
                .semesterNumber(r.getSemesterNumber())
                .totalCredits(r.getTotalCredits())
                .earnedCredits(r.getEarnedCredits())
                .sgpa(r.getSgpa())
                .cgpa(r.getCgpa())
                .status(r.getStatus())
                .build();
    }
}
