package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    Optional<Assignment> findByPublicIdAndIsDeletedFalse(UUID publicId);

    List<Assignment> findByFacultyIdAndIsDeletedFalseOrderByDueDateDesc(Long facultyId);

    List<Assignment> findByCourseIdAndIsDeletedFalseOrderByDueDateDesc(Long courseId);

    @Query("SELECT a FROM Assignment a WHERE a.isDeleted = false AND a.course.id IN " +
           "(SELECT c.id FROM Course c WHERE c.program.id = :programId) " +
           "AND a.status = 'PUBLISHED' ORDER BY a.dueDate ASC")
    List<Assignment> findPublishedByProgramId(@Param("programId") Long programId);

    @Query("SELECT a FROM Assignment a WHERE a.isDeleted = false AND a.section.id = :sectionId " +
           "AND a.status = 'PUBLISHED' ORDER BY a.dueDate ASC")
    List<Assignment> findPublishedBySectionId(@Param("sectionId") Long sectionId);

    List<Assignment> findByStatusAndIsDeletedFalse(String status);
}
