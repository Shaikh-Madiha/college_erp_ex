package in.college.erp.modules.auth.repository;

import in.college.erp.modules.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByPublicId(UUID publicId);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<User> findByCollegeIdAndIsDeletedFalse(Long collegeId);

    List<User> findByDepartmentIdAndIsDeletedFalse(Long departmentId);

    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName AND u.isDeleted = false")
    List<User> findByRoleName(@Param("roleName") String roleName);

    @Query("SELECT u FROM User u JOIN u.roles r WHERE u.college.id = :collegeId AND r.name = :roleName AND u.isDeleted = false")
    List<User> findByCollegeIdAndRoleName(@Param("collegeId") Long collegeId, @Param("roleName") String roleName);

    @Query("SELECT DISTINCT u FROM User u " +
           "LEFT JOIN FETCH u.roles r " +
           "LEFT JOIN FETCH r.permissions " +
           "LEFT JOIN FETCH u.college " +
           "LEFT JOIN FETCH u.department " +
           "WHERE (u.username = :loginId OR u.email = :loginId) AND u.isDeleted = false")
    Optional<User> findByUsernameOrEmailWithRolesAndPermissions(@Param("loginId") String loginId);

    @Query("SELECT DISTINCT u FROM User u " +
           "LEFT JOIN FETCH u.roles r " +
           "LEFT JOIN FETCH r.permissions " +
           "LEFT JOIN FETCH u.college " +
           "LEFT JOIN FETCH u.department " +
           "WHERE u.publicId = :publicId AND u.isDeleted = false")
    Optional<User> findByPublicIdWithRolesAndPermissions(@Param("publicId") UUID publicId);

    @Query("SELECT DISTINCT u FROM User u " +
           "LEFT JOIN FETCH u.roles r " +
           "LEFT JOIN FETCH r.permissions " +
           "LEFT JOIN FETCH u.college " +
           "LEFT JOIN FETCH u.department " +
           "WHERE u.id = :id AND u.isDeleted = false")
    Optional<User> findByIdWithRolesAndPermissions(@Param("id") Long id);
}
