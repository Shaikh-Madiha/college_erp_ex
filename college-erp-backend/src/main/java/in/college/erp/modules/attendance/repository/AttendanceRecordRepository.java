package in.college.erp.modules.attendance.repository;

import in.college.erp.modules.attendance.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    Optional<AttendanceRecord> findByPublicId(UUID publicId);

    List<AttendanceRecord> findBySessionIdAndIsDeletedFalse(Long sessionId);

    Optional<AttendanceRecord> findBySessionIdAndStudentId(Long sessionId, Long studentId);

    @Query("SELECT COUNT(r) FROM AttendanceRecord r WHERE r.isDeleted = false " +
            "AND r.student.id = :studentId " +
            "AND r.session.course.id = :courseId")
    long countTotalSessionsForStudentAndCourse(
            @Param("studentId") Long studentId,
            @Param("courseId") Long courseId
    );

    @Query("SELECT COUNT(r) FROM AttendanceRecord r WHERE r.isDeleted = false " +
            "AND r.student.id = :studentId " +
            "AND r.session.course.id = :courseId " +
            "AND r.status IN ('PRESENT', 'ON_DUTY')")
    long countAttendedSessionsForStudentAndCourse(
            @Param("studentId") Long studentId,
            @Param("courseId") Long courseId
    );

    @Query("SELECT r.session.course.id, COUNT(r), " +
            "SUM(CASE WHEN r.status IN ('PRESENT', 'ON_DUTY') THEN 1 ELSE 0 END) " +
            "FROM AttendanceRecord r " +
            "WHERE r.isDeleted = false AND r.student.id = :studentId " +
            "GROUP BY r.session.course.id")
    List<Object[]> getCourseWiseAttendanceStatsForStudent(@Param("studentId") Long studentId);

    @Query("SELECT r.student.id, r.session.course.id, COUNT(r), " +
            "SUM(CASE WHEN r.status IN ('PRESENT', 'ON_DUTY') THEN 1 ELSE 0 END) " +
            "FROM AttendanceRecord r " +
            "WHERE r.isDeleted = false AND r.session.isDeleted = false " +
            "AND (:collegeId IS NULL OR r.session.college.id = :collegeId) " +
            "AND (:courseId IS NULL OR r.session.course.id = :courseId) " +
            "AND (:sectionId IS NULL OR r.session.section.id = :sectionId) " +
            "GROUP BY r.student.id, r.session.course.id")
    List<Object[]> getAggregateAttendanceGrouped(
            @Param("collegeId") Long collegeId,
            @Param("courseId") Long courseId,
            @Param("sectionId") Long sectionId
    );

    @Query("SELECT r FROM AttendanceRecord r " +
            "JOIN FETCH r.session s " +
            "JOIN FETCH s.course c " +
            "JOIN FETCH s.section sec " +
            "JOIN FETCH s.faculty f " +
            "WHERE r.isDeleted = false AND s.isDeleted = false " +
            "AND r.student.id = :studentId " +
            "ORDER BY s.sessionDate DESC, s.periodNumber DESC, r.id DESC")
    List<AttendanceRecord> findHistoryByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT CASE WHEN COUNT(r) = 0 THEN 0.0 ELSE " +
            "100.0 * SUM(CASE WHEN r.status IN ('PRESENT', 'ON_DUTY') THEN 1 ELSE 0 END) / COUNT(r) END " +
            "FROM AttendanceRecord r WHERE r.isDeleted = false AND r.session.isDeleted = false " +
            "AND r.session.status = 'COMPLETED' AND (:collegeId IS NULL OR r.session.college.id = :collegeId)")
    Double attendanceRateByCollege(@Param("collegeId") Long collegeId);

    @Query(value = "SELECT COUNT(*) FROM (" +
            "SELECT ar.student_id, s.course_id FROM attendance_records ar " +
            "JOIN attendance_sessions s ON s.id = ar.session_id " +
            "WHERE ar.is_deleted = false AND s.is_deleted = false AND s.status = 'COMPLETED' " +
            "AND (:collegeId IS NULL OR s.college_id = :collegeId) " +
            "GROUP BY ar.student_id, s.course_id " +
            "HAVING 100.0 * SUM(CASE WHEN ar.status IN ('PRESENT', 'ON_DUTY') THEN 1 ELSE 0 END) / COUNT(*) < 75" +
            ") shortage_groups", nativeQuery = true)
    long countStudentsWithAttendanceShortage(@Param("collegeId") Long collegeId);
}
