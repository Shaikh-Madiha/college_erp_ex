package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.ExamTerm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamTermRepository extends JpaRepository<ExamTerm, Long> {
    List<ExamTerm> findByCollegeIdAndIsDeletedFalse(Long collegeId);
    List<ExamTerm> findByAcademicYearIdAndIsDeletedFalse(Long academicYearId);
    long countByCollegeIdAndIsDeletedFalse(Long collegeId);
    long countByIsDeletedFalse();
}
