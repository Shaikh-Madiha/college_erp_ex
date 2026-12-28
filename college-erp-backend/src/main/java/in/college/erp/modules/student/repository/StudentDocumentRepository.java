package in.college.erp.modules.student.repository;

import in.college.erp.modules.student.entity.StudentDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {
    List<StudentDocument> findByStudentIdAndIsDeletedFalse(Long studentId);
    Optional<StudentDocument> findByPublicId(UUID publicId);
}
