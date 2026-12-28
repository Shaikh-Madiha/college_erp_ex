package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.FacultyCourseAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FacultyCourseAllocationRepository extends JpaRepository<FacultyCourseAllocation, Long> {

    Optional<FacultyCourseAllocation> findByPublicId(UUID publicId);

    List<FacultyCourseAllocation> findByFacultyIdAndIsDeletedFalse(Long facultyId);

    List<FacultyCourseAllocation> findByCourseIdAndIsDeletedFalse(Long courseId);

    List<FacultyCourseAllocation> findBySectionIdAndIsDeletedFalse(Long sectionId);

    @Query("SELECT a FROM FacultyCourseAllocation a WHERE a.isDeleted = false AND (:collegeId IS NULL OR a.faculty.college.id = :collegeId)")
    List<FacultyCourseAllocation> findByCollegeIdAndIsDeletedFalse(@Param("collegeId") Long collegeId);

    boolean existsByFacultyIdAndCourseIdAndSectionIdAndAcademicYearIdAndIsDeletedFalse(
            Long facultyId, Long courseId, Long sectionId, Long academicYearId
    );
}
