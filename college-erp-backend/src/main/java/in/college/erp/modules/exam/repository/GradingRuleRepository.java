package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.GradingRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GradingRuleRepository extends JpaRepository<GradingRule, Long> {
    List<GradingRule> findByCollegeIdAndIsDeletedFalseOrderByMinPercentageDesc(Long collegeId);
}
