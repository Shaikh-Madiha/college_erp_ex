package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.StudentSgpaRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentSgpaRecordRepository extends JpaRepository<StudentSgpaRecord, Long> {
    List<StudentSgpaRecord> findByStudentIdAndIsDeletedFalseOrderBySemesterNumberAsc(Long studentId);
    Optional<StudentSgpaRecord> findByStudentIdAndSemesterNumberAndIsDeletedFalse(Long studentId, Integer semesterNumber);
    List<StudentSgpaRecord> findByProgramIdAndSemesterNumberAndIsDeletedFalse(Long programId, Integer semesterNumber);

    List<StudentSgpaRecord> findByStudent_College_IdAndIsDeletedFalse(Long collegeId);

    List<StudentSgpaRecord> findByIsDeletedFalse();

    @Query("SELECT AVG(r.sgpa) FROM StudentSgpaRecord r WHERE r.isDeleted = false " +
            "AND (:collegeId IS NULL OR r.student.college.id = :collegeId)")
    java.math.BigDecimal averageSgpaByCollege(@Param("collegeId") Long collegeId);
}
