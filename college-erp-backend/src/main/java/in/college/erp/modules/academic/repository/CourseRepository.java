package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.Course;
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
public interface CourseRepository extends JpaRepository<Course, Long> {

    @Query("SELECT COUNT(c) FROM Course c WHERE c.isDeleted = false " +
            "AND (:collegeId IS NULL OR c.department.college.id = :collegeId)")
    long countActiveCoursesByCollege(@Param("collegeId") Long collegeId);

    Optional<Course> findByPublicId(UUID publicId);

    Optional<Course> findByIdAndIsDeletedFalse(Long id);

    boolean existsByDepartmentIdAndCodeAndIsDeletedFalse(Long departmentId, String code);

    List<Course> findByDepartmentIdAndIsDeletedFalse(Long departmentId);

    List<Course> findByProgramIdAndSemesterNumberAndIsDeletedFalse(Long programId, Integer semesterNumber);

    @Query("SELECT c FROM Course c WHERE c.isDeleted = false " +
            "AND (:collegeId IS NULL OR c.department.college.id = :collegeId) " +
            "AND (:departmentId IS NULL OR c.department.id = :departmentId) " +
            "AND (:programId IS NULL OR c.program.id = :programId) " +
            "AND (:semesterNumber IS NULL OR c.semesterNumber = :semesterNumber) " +
            "AND (CAST(:search AS string) IS NULL OR " +
            "LOWER(c.name) LIKE CAST(:search AS string) OR " +
            "LOWER(c.code) LIKE CAST(:search AS string))")
    Page<Course> searchCourses(
            @Param("collegeId") Long collegeId,
            @Param("departmentId") Long departmentId,
            @Param("programId") Long programId,
            @Param("semesterNumber") Integer semesterNumber,
            @Param("search") String search,
            Pageable pageable
    );
}
