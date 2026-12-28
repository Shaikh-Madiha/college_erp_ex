package in.college.erp.modules.institution.repository;

import in.college.erp.modules.institution.entity.Campus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CampusRepository extends JpaRepository<Campus, Long> {

    List<Campus> findByCollegeIdAndIsDeletedFalse(Long collegeId);

    List<Campus> findByCollegeTenantTenantIdAndIsDeletedFalse(String tenantId);

    Optional<Campus> findByPublicId(UUID publicId);
}
