package in.college.erp.modules.institution.repository;

import in.college.erp.modules.institution.entity.College;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CollegeRepository extends JpaRepository<College, Long> {

    Optional<College> findByCode(String code);

    Optional<College> findByPublicId(UUID publicId);

    Optional<College> findByIdAndIsDeletedFalse(Long id);

    boolean existsByCode(String code);

    List<College> findAllByIsDeletedFalse();

    List<College> findByTenantTenantIdAndIsDeletedFalse(String tenantId);

    List<College> findByUniversityIdAndIsDeletedFalse(Long universityId);

    List<College> findByUniversityUniversityCodeAndIsDeletedFalse(String universityCode);

    long countByUniversityIdAndIsDeletedFalse(Long universityId);
}
