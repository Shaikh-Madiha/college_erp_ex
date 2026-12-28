package in.college.erp.modules.student.repository;

import in.college.erp.modules.student.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {

    Optional<Student> findByPublicId(UUID publicId);

    Optional<Student> findByPublicIdAndIsDeletedFalse(UUID publicId);

    Optional<Student> findByUserId(Long userId);

    Optional<Student> findByUserIdAndPublicId(Long userId, UUID publicId);

    Optional<Student> findByUserIdAndEnrolmentNoAndIsDeletedFalse(Long userId, String enrolmentNo);

    Optional<Student> findByIdAndIsDeletedFalse(Long id);

    Optional<Student> findByEnrolmentNoAndIsDeletedFalse(String enrolmentNo);

    boolean existsByEnrolmentNo(String enrolmentNo);

    boolean existsByEmailAndIsDeletedFalse(String email);

    @Query(value = "SELECT nextval('student_enrolment_seq')", nativeQuery = true)
    long nextEnrolmentSequenceValue();

    long countByCollegeIdAndProgramId(Long collegeId, Long programId);

    long countByCollegeIdAndIsDeletedFalse(Long collegeId);

    long countByDepartmentIdAndIsDeletedFalse(Long departmentId);

    Page<Student> findByCollegeIdAndIsDeletedFalse(Long collegeId, Pageable pageable);

    List<Student> findBySectionIdAndIsDeletedFalse(Long sectionId);

    List<Student> findByProgramIdAndCurrentSemesterAndIsDeletedFalse(Long programId, Integer currentSemester);

    List<Student> findByProgramIdAndIsDeletedFalse(Long programId);

    long countByIsDeletedFalse();

    @Query("SELECT s FROM Student s WHERE s.isDeleted = false " +
            "AND (:collegeId IS NULL OR s.college.id = :collegeId) " +
            "AND (:departmentId IS NULL OR s.department.id = :departmentId) " +
            "AND (:programId IS NULL OR s.program.id = :programId) " +
            "AND (:sectionId IS NULL OR s.section.id = :sectionId) " +
            "AND (:semester IS NULL OR s.currentSemester = :semester) " +
            "AND (:status IS NULL OR s.status = :status) " +
            "AND (CAST(:search AS string) IS NULL OR " +
            "LOWER(s.firstName) LIKE CAST(:search AS string) OR " +
            "LOWER(s.lastName) LIKE CAST(:search AS string) OR " +
            "LOWER(s.enrolmentNo) LIKE CAST(:search AS string) OR " +
            "LOWER(s.email) LIKE CAST(:search AS string))")
    Page<Student> searchStudentsScoped(
            @Param("collegeId") Long collegeId,
            @Param("departmentId") Long departmentId,
            @Param("programId") Long programId,
            @Param("sectionId") Long sectionId,
            @Param("semester") Integer semester,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("SELECT s FROM Student s WHERE s.isDeleted = false " +
            "AND (:collegeId IS NULL OR s.college.id = :collegeId) " +
            "AND (:programId IS NULL OR s.program.id = :programId) " +
            "AND (:sectionId IS NULL OR s.section.id = :sectionId) " +
            "AND (:semester IS NULL OR s.currentSemester = :semester) " +
            "AND (:status IS NULL OR s.status = :status) " +
            "AND (CAST(:search AS string) IS NULL OR " +
            "LOWER(s.firstName) LIKE CAST(:search AS string) OR " +
            "LOWER(s.lastName) LIKE CAST(:search AS string) OR " +
            "LOWER(s.enrolmentNo) LIKE CAST(:search AS string) OR " +
            "LOWER(s.email) LIKE CAST(:search AS string))")
    Page<Student> searchStudents(
            @Param("collegeId") Long collegeId,
            @Param("programId") Long programId,
            @Param("sectionId") Long sectionId,
            @Param("semester") Integer semester,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("SELECT DISTINCT s FROM Student s WHERE s.isDeleted = false " +
            "AND (:collegeId IS NULL OR s.college.id = :collegeId) " +
            "AND (s.section.id IN :sectionIds) " +
            "AND (:programId IS NULL OR s.program.id = :programId) " +
            "AND (:sectionId IS NULL OR s.section.id = :sectionId) " +
            "AND (:semester IS NULL OR s.currentSemester = :semester) " +
            "AND (:status IS NULL OR s.status = :status) " +
            "AND (CAST(:search AS string) IS NULL OR " +
            "LOWER(s.firstName) LIKE CAST(:search AS string) OR " +
            "LOWER(s.lastName) LIKE CAST(:search AS string) OR " +
            "LOWER(s.enrolmentNo) LIKE CAST(:search AS string) OR " +
            "LOWER(s.email) LIKE CAST(:search AS string))")
    Page<Student> searchStudentsBySectionIds(
            @Param("collegeId") Long collegeId,
            @Param("sectionIds") List<Long> sectionIds,
            @Param("programId") Long programId,
            @Param("sectionId") Long sectionId,
            @Param("semester") Integer semester,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable
    );
}
