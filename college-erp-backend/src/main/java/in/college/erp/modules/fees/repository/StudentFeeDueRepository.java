package in.college.erp.modules.fees.repository;

import in.college.erp.modules.fees.entity.StudentFeeDue;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentFeeDueRepository extends JpaRepository<StudentFeeDue, Long> {
    boolean existsByIdAndStudent_User_Id(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from StudentFeeDue d where d.id = :id and d.isDeleted = false")
    Optional<StudentFeeDue> findByIdForUpdate(@Param("id") Long id);
    List<StudentFeeDue> findByStudentIdAndIsDeletedFalse(Long studentId);
    Optional<StudentFeeDue> findByStudentIdAndFeeStructureIdAndIsDeletedFalse(Long studentId, Long feeStructureId);
    
    @Query("SELECT d FROM StudentFeeDue d WHERE d.isDeleted = false " +
           "AND (:status IS NULL OR d.status = :status) " +
           "AND (:collegeId IS NULL OR d.student.college.id = :collegeId)")
    Page<StudentFeeDue> findAllWithFilters(@Param("collegeId") Long collegeId,
                                          @Param("status") String status,
                                          Pageable pageable);

    long countByStatusAndIsDeletedFalse(String status);

    @Query("SELECT COALESCE(SUM(d.paidAmount), 0) FROM StudentFeeDue d WHERE d.isDeleted = false")
    BigDecimal sumTotalPaid();

    @Query("SELECT COALESCE(SUM(d.paidAmount), 0) FROM StudentFeeDue d WHERE d.isDeleted = false AND d.student.college.id = :collegeId")
    BigDecimal sumTotalPaidByCollege(@Param("collegeId") Long collegeId);

    @Query("SELECT COALESCE(SUM(d.dueAmount), 0) FROM StudentFeeDue d WHERE d.isDeleted = false")
    BigDecimal sumTotalDue();

    @Query("SELECT COALESCE(SUM(d.dueAmount), 0) FROM StudentFeeDue d WHERE d.isDeleted = false AND d.student.college.id = :collegeId")
    BigDecimal sumTotalDueByCollege(@Param("collegeId") Long collegeId);

    @Query("SELECT COUNT(d) FROM StudentFeeDue d WHERE d.status = :status AND d.isDeleted = false AND d.student.college.id = :collegeId")
    long countByStatusAndCollege(@Param("status") String status, @Param("collegeId") Long collegeId);
}
