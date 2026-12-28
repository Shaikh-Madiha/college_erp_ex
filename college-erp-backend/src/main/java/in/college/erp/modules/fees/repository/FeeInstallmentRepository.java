package in.college.erp.modules.fees.repository;

import in.college.erp.modules.fees.entity.FeeInstallment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FeeInstallmentRepository extends JpaRepository<FeeInstallment, Long> {
    List<FeeInstallment> findByStudentFeeDueIdAndIsDeletedFalseOrderByInstallmentNumberAsc(Long studentFeeDueId);
}
