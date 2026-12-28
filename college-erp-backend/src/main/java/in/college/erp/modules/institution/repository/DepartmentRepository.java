package in.college.erp.modules.institution.repository;

import in.college.erp.modules.institution.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByIdAndIsDeletedFalse(Long id);

    Optional<Department> findByCollegeIdAndCode(Long collegeId, String code);

    List<Department> findByCollegeIdAndIsDeletedFalse(Long collegeId);

    long countByCollegeIdAndIsDeletedFalse(Long collegeId);

    long countByIsDeletedFalse();

    Page<Department> findByCollegeIdAndIsDeletedFalse(Long collegeId, Pageable pageable);

    Page<Department> findByIsDeletedFalse(Pageable pageable);

    Page<Department> findByCollegeIdInAndIsDeletedFalse(List<Long> collegeIds, Pageable pageable);

    List<Department> findByCollegeTenantTenantIdAndIsDeletedFalse(String tenantId);

    Optional<Department> findByPublicId(UUID publicId);

    boolean existsByCollegeIdAndCode(Long collegeId, String code);
}
