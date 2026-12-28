package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.AssignmentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {

    Optional<AssignmentSubmission> findByPublicIdAndIsDeletedFalse(UUID publicId);

    Optional<AssignmentSubmission> findByAssignmentIdAndStudentIdAndIsDeletedFalse(Long assignmentId, Long studentId);

    List<AssignmentSubmission> findByAssignmentIdAndIsDeletedFalseOrderBySubmittedAtDesc(Long assignmentId);

    List<AssignmentSubmission> findByStudentIdAndIsDeletedFalseOrderBySubmittedAtDesc(Long studentId);
}
