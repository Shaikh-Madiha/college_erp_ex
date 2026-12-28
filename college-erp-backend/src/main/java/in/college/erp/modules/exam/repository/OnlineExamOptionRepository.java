package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.OnlineExamOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OnlineExamOptionRepository extends JpaRepository<OnlineExamOption, Long> {

    List<OnlineExamOption> findByQuestionIdOrderByOrderSeqAsc(Long questionId);
}
