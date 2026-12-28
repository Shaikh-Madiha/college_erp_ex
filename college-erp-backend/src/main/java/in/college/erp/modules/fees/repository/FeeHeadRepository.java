package in.college.erp.modules.fees.repository;

import in.college.erp.modules.fees.entity.FeeHead;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeeHeadRepository extends JpaRepository<FeeHead, Long> {
    List<FeeHead> findByCollegeIdAndIsDeletedFalse(Long collegeId);
    Optional<FeeHead> findByCollegeIdAndCodeAndIsDeletedFalse(Long collegeId, String code);
}
