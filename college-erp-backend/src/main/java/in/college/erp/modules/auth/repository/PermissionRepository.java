package in.college.erp.modules.auth.repository;

import in.college.erp.modules.auth.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {

    Optional<Permission> findByName(String name);

    Optional<Permission> findByPublicId(UUID publicId);

    List<Permission> findByModule(String module);

    boolean existsByName(String name);
}
