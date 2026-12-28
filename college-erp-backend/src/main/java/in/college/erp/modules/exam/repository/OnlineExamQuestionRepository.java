package in.college.erp.modules.exam.repository;

import in.college.erp.modules.exam.entity.OnlineExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OnlineExamQuestionRepository extends JpaRepository<OnlineExamQuestion, Long> {

    List<OnlineExamQuestion> findByOnlineExamIdOrderByOrderSeqAsc(Long onlineExamId);
}
