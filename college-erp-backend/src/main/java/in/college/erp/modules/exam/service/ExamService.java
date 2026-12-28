package in.college.erp.modules.exam.service;

import in.college.erp.modules.exam.dto.BulkMarksEntryRequest;
import in.college.erp.modules.exam.dto.CourseExamDto;
import in.college.erp.modules.exam.dto.CreateCourseExamRequest;
import in.college.erp.modules.exam.dto.CreateExamTermRequest;
import in.college.erp.modules.exam.dto.ExamStatsDto;
import in.college.erp.modules.exam.dto.ExamTermDto;
import in.college.erp.modules.exam.dto.GradingRuleDto;
import in.college.erp.modules.exam.dto.ModerateMarksRequest;
import in.college.erp.modules.exam.dto.SaveGradingRulesRequest;
import in.college.erp.modules.exam.dto.StudentExamMarkDto;
import in.college.erp.modules.exam.dto.StudentGradeSheetDto;
import in.college.erp.modules.exam.dto.StudentSgpaDto;

import java.util.List;

public interface ExamService {
    List<ExamTermDto> getExamTerms(Long collegeId);
    ExamTermDto createExamTerm(CreateExamTermRequest request);

    List<CourseExamDto> getCourseExams(Long examTermId);
    CourseExamDto createCourseExam(CreateCourseExamRequest request);

    List<StudentExamMarkDto> getMarksByCourseExam(Long courseExamId);
    List<StudentExamMarkDto> recordBulkMarks(BulkMarksEntryRequest request);

    CourseExamDto submitCourseExamMarks(Long courseExamId);
    CourseExamDto moderateCourseExamMarks(Long courseExamId, ModerateMarksRequest request);
    CourseExamDto approveCourseExamMarks(Long courseExamId);
    CourseExamDto publishCourseExamResults(Long courseExamId);
    CourseExamDto reopenCourseExamMarks(Long courseExamId);

    List<GradingRuleDto> getGradingRules(Long collegeId);
    List<GradingRuleDto> saveGradingRules(SaveGradingRulesRequest request);

    List<CourseExamDto> getStudentExamSchedule(Long studentId);

    List<StudentSgpaDto> calculateCohortSgpa(Long programId, Long academicYearId, Integer semesterNumber);
    StudentGradeSheetDto getStudentGradeSheet(Long studentId, Integer semesterNumber);
    ExamStatsDto getExamStats(Long collegeId);
}
