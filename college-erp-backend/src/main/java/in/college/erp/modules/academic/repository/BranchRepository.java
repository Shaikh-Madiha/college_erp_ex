package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {

    Optional<Branch> findByProgramIdAndCode(Long programId, String code);

    Optional<Branch> findByPublicId(UUID publicId);

    List<Branch> findByProgramIdAndIsDeletedFalse(Long programId);
}
