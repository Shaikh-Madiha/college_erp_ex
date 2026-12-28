package in.college.erp.modules.faculty.repository;

import in.college.erp.modules.faculty.entity.Faculty;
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
public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    Optional<Faculty> findByPublicId(UUID publicId);

    Optional<Faculty> findByUserId(Long userId);

    Optional<Faculty> findByIdAndIsDeletedFalse(Long id);

    Optional<Faculty> findByEmployeeIdAndIsDeletedFalse(String employeeId);

    boolean existsByEmployeeId(String employeeId);

    boolean existsByEmailAndIsDeletedFalse(String email);

    long countByCollegeIdAndDepartmentId(Long collegeId, Long departmentId);

    long countByCollegeIdAndIsDeletedFalse(Long collegeId);

    long countByDepartmentIdAndIsDeletedFalse(Long departmentId);

    long countByIsDeletedFalse();

    List<Faculty> findByDepartmentIdAndIsDeletedFalse(Long departmentId);

    @Query("SELECT f FROM Faculty f WHERE f.isDeleted = false " +
            "AND (:collegeId IS NULL OR f.college.id = :collegeId) " +
            "AND (:departmentId IS NULL OR f.department.id = :departmentId) " +
            "AND (:designation IS NULL OR f.designation = :designation) " +
            "AND (:status IS NULL OR f.status = :status) " +
            "AND (CAST(:search AS string) IS NULL OR " +
            "LOWER(f.firstName) LIKE CAST(:search AS string) OR " +
            "LOWER(f.lastName) LIKE CAST(:search AS string) OR " +
            "LOWER(f.employeeId) LIKE CAST(:search AS string) OR " +
            "LOWER(f.email) LIKE CAST(:search AS string))")
    Page<Faculty> searchFaculty(
            @Param("collegeId") Long collegeId,
            @Param("departmentId") Long departmentId,
            @Param("designation") String designation,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable
    );
}
