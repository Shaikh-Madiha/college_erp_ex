package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.CourseExam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseExamRepository extends JpaRepository<CourseExam, Long> {
    List<CourseExam> findByExamTermIdAndIsDeletedFalse(Long examTermId);
    Optional<CourseExam> findByExamTermIdAndCourseIdAndIsDeletedFalse(Long examTermId, Long courseId);
    List<CourseExam> findByExamTerm_College_IdAndIsDeletedFalseOrderByExamDateAsc(Long collegeId);

    long countByExamTerm_College_IdAndIsDeletedFalse(Long collegeId);

    long countByIsDeletedFalse();
}
