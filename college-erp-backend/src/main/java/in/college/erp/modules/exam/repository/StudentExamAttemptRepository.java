package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.StudentExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudentExamAttemptRepository extends JpaRepository<StudentExamAttempt, Long> {

    Optional<StudentExamAttempt> findByPublicIdAndIsDeletedFalse(UUID publicId);

    Optional<StudentExamAttempt> findByOnlineExamIdAndStudentIdAndIsDeletedFalse(Long onlineExamId, Long studentId);

    List<StudentExamAttempt> findByOnlineExamIdAndIsDeletedFalse(Long onlineExamId);

    List<StudentExamAttempt> findByStudentIdAndIsDeletedFalse(Long studentId);
}
