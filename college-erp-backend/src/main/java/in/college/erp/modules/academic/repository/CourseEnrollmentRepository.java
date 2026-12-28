package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.CourseEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {

    Optional<CourseEnrollment> findByPublicIdAndIsDeletedFalse(UUID publicId);

    List<CourseEnrollment> findByStudentIdAndIsDeletedFalse(Long studentId);

    List<CourseEnrollment> findByCourseIdAndIsDeletedFalse(Long courseId);

    List<CourseEnrollment> findByCollegeIdAndIsDeletedFalse(Long collegeId);

    boolean existsByStudentIdAndCourseIdAndAcademicYearIdAndIsDeletedFalse(
            Long studentId, Long courseId, Long academicYearId
    );
}
