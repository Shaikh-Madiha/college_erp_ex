package in.college.erp.modules.institution.repository;

import in.college.erp.modules.institution.entity.UserCollege;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserCollegeRepository extends JpaRepository<UserCollege, Long> {

    List<UserCollege> findByUserId(Long userId);

    List<UserCollege> findByCollegeId(Long collegeId);

    Optional<UserCollege> findByUserIdAndCollegeId(Long userId, Long collegeId);

    boolean existsByUserIdAndCollegeId(Long userId, Long collegeId);
}
