package in.college.erp.modules.fees.entity;

import in.college.erp.common.entity.BaseAuditableEntity;
import in.college.erp.modules.student.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "fee_payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"studentFeeDue", "student"})
public class FeePayment extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_fee_due_id", nullable = false)
    private StudentFeeDue studentFeeDue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "receipt_number", length = 100, nullable = false, unique = true)
    private String receiptNumber;

    @Column(name = "amount_paid", precision = 12, scale = 2, nullable = false)
    private BigDecimal amountPaid;

    @Builder.Default
    @Column(name = "payment_date", nullable = false)
    private Instant paymentDate = Instant.now();

    @Builder.Default
    @Column(name = "payment_mode", length = 30, nullable = false)
    private String paymentMode = "ONLINE"; // CASH, UPI, CARD, NET_BANKING, DEMAND_DRAFT, ONLINE

    @Column(name = "transaction_reference", length = 100)
    private String transactionReference;

    @Builder.Default
    @Column(name = "status", length = 30, nullable = false)
    private String status = "SUCCESS"; // SUCCESS, FAILED, REFUNDED, CANCELLED

    @Column(name = "remarks", length = 255)
    private String remarks;

    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    @Builder.Default
    @Column(name = "verified_status", length = 30, nullable = false)
    private String verifiedStatus = "VERIFIED";

    @Builder.Default
    @Column(name = "refund_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(name = "refund_reason", length = 255)
    private String refundReason;

    @Column(name = "refunded_at")
    private Instant refundedAt;

    @Column(name = "installment_number")
    private Integer installmentNumber;
}
