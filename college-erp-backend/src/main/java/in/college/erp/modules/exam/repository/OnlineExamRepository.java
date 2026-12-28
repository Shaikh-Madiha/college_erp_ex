package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.OnlineExam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OnlineExamRepository extends JpaRepository<OnlineExam, Long> {

    Optional<OnlineExam> findByPublicIdAndIsDeletedFalse(UUID publicId);

    List<OnlineExam> findByFacultyIdAndIsDeletedFalseOrderByStartTimeDesc(Long facultyId);

    List<OnlineExam> findByCourseIdAndIsDeletedFalseOrderByStartTimeDesc(Long courseId);

    @Query("SELECT e FROM OnlineExam e WHERE e.isDeleted = false AND e.section.id = :sectionId " +
           "AND e.status IN ('SCHEDULED', 'ACTIVE') ORDER BY e.startTime ASC")
    List<OnlineExam> findAvailableBySectionId(@Param("sectionId") Long sectionId);

    @Query("SELECT e FROM OnlineExam e WHERE e.isDeleted = false AND e.course.id IN " +
           "(SELECT c.id FROM Course c WHERE c.program.id = :programId) " +
           "AND e.status IN ('SCHEDULED', 'ACTIVE') ORDER BY e.startTime ASC")
    List<OnlineExam> findAvailableByProgramId(@Param("programId") Long programId);
}
