package in.college.erp.modules.academic.repository;

import in.college.erp.modules.academic.entity.AdminDepartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdminDepartmentRepository extends JpaRepository<AdminDepartment, Long> {

    List<AdminDepartment> findByUserId(Long userId);

    List<AdminDepartment> findByDepartmentId(Long departmentId);

    Optional<AdminDepartment> findByUserIdAndDepartmentId(Long userId, Long departmentId);

    void deleteByUserIdAndDepartmentId(Long userId, Long departmentId);

    void deleteByUserId(Long userId);
}
