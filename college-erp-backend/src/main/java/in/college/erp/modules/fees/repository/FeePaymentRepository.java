package in.college.erp.modules.fees.repository;

import in.college.erp.modules.fees.entity.FeePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface FeePaymentRepository extends JpaRepository<FeePayment, Long> {
    Optional<FeePayment> findByReceiptNumberAndIsDeletedFalse(String receiptNumber);
    Optional<FeePayment> findByPublicIdAndIsDeletedFalse(java.util.UUID publicId);
    Optional<FeePayment> findByStudentFeeDueIdAndIdempotencyKeyAndIsDeletedFalse(Long studentFeeDueId, String idempotencyKey);
    boolean existsByTransactionReferenceAndStatusAndIsDeletedFalse(String transactionReference, String status);
    boolean existsByReceiptNumberAndStudent_User_IdAndIsDeletedFalse(String receiptNumber, Long userId);
    List<FeePayment> findByStudentIdAndIsDeletedFalseOrderByPaymentDateDesc(Long studentId);
    List<FeePayment> findByStudentFeeDueIdAndIsDeletedFalseOrderByPaymentDateDesc(Long studentFeeDueId);

    @Query("SELECT p FROM FeePayment p WHERE p.isDeleted = false AND (:collegeId IS NULL OR p.student.college.id = :collegeId) ORDER BY p.paymentDate DESC")
    List<FeePayment> findRecentByCollege(@Param("collegeId") Long collegeId);
    
    @Query("SELECT COALESCE(SUM(p.amountPaid), 0) FROM FeePayment p WHERE p.status = 'SUCCESS' AND p.isDeleted = false")
    BigDecimal sumTotalSuccessfulPayments();

    long countByStatusAndIsDeletedFalse(String status);

    @Query("SELECT COUNT(p) FROM FeePayment p WHERE p.status = :status AND p.isDeleted = false AND p.student.college.id = :collegeId")
    long countByStatusAndCollege(@Param("status") String status, @Param("collegeId") Long collegeId);
}
