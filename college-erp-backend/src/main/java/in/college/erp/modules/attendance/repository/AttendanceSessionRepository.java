package in.college.erp.modules.attendance.repository;

import in.college.erp.modules.attendance.entity.AttendanceSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    Optional<AttendanceSession> findByPublicId(UUID publicId);

    Optional<AttendanceSession> findByIdAndIsDeletedFalse(Long id);

    boolean existsByCourseIdAndSectionIdAndSessionDateAndPeriodNumberAndIsDeletedFalse(
            Long courseId, Long sectionId, LocalDate sessionDate, Integer periodNumber
    );

    List<AttendanceSession> findByCourseIdAndSectionIdAndSessionDateAndIsDeletedFalse(
            Long courseId, Long sectionId, LocalDate sessionDate
    );

    @Query("SELECT s FROM AttendanceSession s WHERE s.isDeleted = false " +
            "AND (:collegeId IS NULL OR s.college.id = :collegeId) " +
            "AND (:courseId IS NULL OR s.course.id = :courseId) " +
            "AND (:sectionId IS NULL OR s.section.id = :sectionId) " +
            "AND (:facultyId IS NULL OR s.faculty.id = :facultyId) " +
            "AND (:sessionDate IS NULL OR s.sessionDate = :sessionDate) " +
            "ORDER BY s.sessionDate DESC, s.periodNumber ASC")
    Page<AttendanceSession> searchSessions(
            @Param("collegeId") Long collegeId,
            @Param("courseId") Long courseId,
            @Param("sectionId") Long sectionId,
            @Param("facultyId") Long facultyId,
            @Param("sessionDate") LocalDate sessionDate,
            Pageable pageable
    );
}
