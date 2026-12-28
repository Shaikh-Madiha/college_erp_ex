package in.college.erp.modules.auth.repository;

import in.college.erp.modules.auth.entity.LoginHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {

    List<LoginHistory> findByUserIdOrderByAttemptedAtDesc(Long userId);

    List<LoginHistory> findByUsernameAttemptedOrderByAttemptedAtDesc(String usernameAttempted);

    List<LoginHistory> findTop50ByOrderByAttemptedAtDesc();
}
