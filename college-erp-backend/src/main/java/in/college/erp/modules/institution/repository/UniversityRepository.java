package in.college.erp.modules.institution.repository;

import in.college.erp.modules.institution.entity.University;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UniversityRepository extends JpaRepository<University, Long>, JpaSpecificationExecutor<University> {

    Optional<University> findByUniversityCode(String universityCode);

    Optional<University> findByPublicId(UUID publicId);

    boolean existsByUniversityCode(String universityCode);

    List<University> findAllByIsActiveTrueOrderByUniversityNameAsc();

    List<University> findAllByOrderByUniversityNameAsc();
}
