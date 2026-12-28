package in.college.erp.modules.fees.repository;

import in.college.erp.modules.fees.entity.FeeStructureItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FeeStructureItemRepository extends JpaRepository<FeeStructureItem, Long> {
    List<FeeStructureItem> findByFeeStructureIdAndIsDeletedFalse(Long feeStructureId);
}
