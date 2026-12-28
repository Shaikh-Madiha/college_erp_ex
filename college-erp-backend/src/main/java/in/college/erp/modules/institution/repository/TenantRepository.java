package in.college.erp.modules.institution.repository;

import in.college.erp.modules.institution.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, String> {
}
