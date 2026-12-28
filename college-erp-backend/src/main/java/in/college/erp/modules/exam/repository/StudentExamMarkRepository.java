package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.StudentExamMark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentExamMarkRepository extends JpaRepository<StudentExamMark, Long> {
    List<StudentExamMark> findByCourseExamIdAndIsDeletedFalse(Long courseExamId);
    Optional<StudentExamMark> findByCourseExamIdAndStudentIdAndIsDeletedFalse(Long courseExamId, Long studentId);
    List<StudentExamMark> findByStudentIdAndIsDeletedFalse(Long studentId);

    @Query("SELECT m FROM StudentExamMark m WHERE m.student.id = :studentId " +
           "AND m.courseExam.examTerm.id = :examTermId AND m.isDeleted = false")
    List<StudentExamMark> findByStudentIdAndExamTermId(Long studentId, Long examTermId);

    long countByIsDeletedFalse();

    @Query("SELECT COUNT(m) FROM StudentExamMark m WHERE m.isDeleted = false " +
            "AND (:collegeId IS NULL OR m.student.college.id = :collegeId)")
    long countActiveMarksByCollege(@Param("collegeId") Long collegeId);
}
