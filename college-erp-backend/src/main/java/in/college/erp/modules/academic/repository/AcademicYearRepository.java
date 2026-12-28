package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {

    Optional<AcademicYear> findByYearName(String yearName);

    Optional<AcademicYear> findByPublicId(UUID publicId);

    Optional<AcademicYear> findByIdAndIsDeletedFalse(Long id);

    Optional<AcademicYear> findByIsCurrentTrue();

    Optional<AcademicYear> findByIsCurrentTrueAndIsDeletedFalse();

    List<AcademicYear> findByCollegeId(Long collegeId);

    Optional<AcademicYear> findByCollegeIdAndIsCurrentTrueAndIsDeletedFalse(Long collegeId);
}
