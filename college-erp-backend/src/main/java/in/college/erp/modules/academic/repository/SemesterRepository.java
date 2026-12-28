package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.Semester;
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
public interface SemesterRepository extends JpaRepository<Semester, Long> {

    Optional<Semester> findByProgramIdAndAcademicYearIdAndSemesterNumber(Long programId, Long academicYearId, int semesterNumber);

    Optional<Semester> findByPublicId(UUID publicId);

    List<Semester> findByProgramIdAndIsDeletedFalse(Long programId);

    Page<Semester> findByProgramIdAndIsDeletedFalse(Long programId, Pageable pageable);

    List<Semester> findByProgramDepartmentCollegeTenantTenantIdAndIsDeletedFalse(String tenantId);

    @Query("SELECT s FROM Semester s WHERE s.program.department.college.id = :collegeId AND s.isDeleted = false")
    List<Semester> findByCollegeId(@Param("collegeId") Long collegeId);

    @Query("SELECT s FROM Semester s WHERE s.program.department.college.id = :collegeId AND s.isDeleted = false")
    Page<Semester> findByCollegeId(@Param("collegeId") Long collegeId, Pageable pageable);
}
