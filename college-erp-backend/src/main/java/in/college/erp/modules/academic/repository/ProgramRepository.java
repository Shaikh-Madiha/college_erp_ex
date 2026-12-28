package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.Program;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProgramRepository extends JpaRepository<Program, Long> {

    Optional<Program> findByDepartmentIdAndCode(Long departmentId, String code);

    Optional<Program> findByPublicId(UUID publicId);

    Optional<Program> findByIdAndIsDeletedFalse(Long id);

    List<Program> findByDepartmentIdAndIsDeletedFalse(Long departmentId);

    Page<Program> findByDepartmentIdAndIsDeletedFalse(Long departmentId, Pageable pageable);

    List<Program> findByDepartmentCollegeTenantTenantIdAndIsDeletedFalse(String tenantId);

    @Query("SELECT p FROM Program p WHERE p.department.college.id = :collegeId AND p.isDeleted = false")
    List<Program> findByCollegeId(@Param("collegeId") Long collegeId);

    @Query("SELECT p FROM Program p WHERE p.department.college.id = :collegeId AND p.isDeleted = false")
    Page<Program> findByCollegeId(@Param("collegeId") Long collegeId, Pageable pageable);

    boolean existsByDepartmentIdAndCode(Long departmentId, String code);
}
