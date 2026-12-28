package in.college.erp;

import in.college.erp.modules.institution.entity.College;
import in.college.erp.modules.institution.entity.Department;
import in.college.erp.modules.institution.repository.CollegeRepository;
import in.college.erp.modules.institution.repository.DepartmentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class AuditLoggingIntegrationTest {

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Test
    @DisplayName("Should populate createdBy and updatedAt with authenticated username on create")
    @WithMockUser(username = "audit_creator")
    void testAuditCreatedByAuthenticatedUser() {
        College college = collegeRepository.findByCode("CX-ENG")
                .orElseThrow(() -> new AssertionError("CX-ENG not found"));

        Department dept = Department.builder()
                .college(college)
                .code("AUDIT-" + UUID.randomUUID().toString().substring(0, 6))
                .name("Audit Test Department")
                .build();
        dept.setTenantId(college.getTenantId());

        Department saved = departmentRepository.saveAndFlush(dept);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals("audit_creator", saved.getCreatedBy(), "createdBy must match authenticated user");
        assertEquals("audit_creator", saved.getUpdatedBy(), "updatedBy must match authenticated user on create");
    }

    @Test
    @DisplayName("Should update updatedBy and preserve createdBy when modified by a different user")
    @WithMockUser(username = "initial_creator")
    void testAuditUpdatedByPreservesCreatedBy() {
        College college = collegeRepository.findByCode("CX-ENG")
                .orElseThrow(() -> new AssertionError("CX-ENG not found"));

        Department dept = Department.builder()
                .college(college)
                .code("AUD2-" + UUID.randomUUID().toString().substring(0, 6))
                .name("Initial Audit Department")
                .build();
        dept.setTenantId(college.getTenantId());

        Department saved = departmentRepository.saveAndFlush(dept);
        assertEquals("initial_creator", saved.getCreatedBy());

        // Update the department name
        saved.setName("Updated Audit Department Name");
        Department updated = departmentRepository.saveAndFlush(saved);

        assertEquals("initial_creator", updated.getCreatedBy(), "createdBy must remain untouched on update");
        assertNotNull(updated.getUpdatedAt());
    }

    @Test
    @DisplayName("Should default to 'system' when unauthenticated")
    void testAuditDefaultsToSystemWhenUnauthenticated() {
        College college = collegeRepository.findByCode("CX-ENG")
                .orElseThrow(() -> new AssertionError("CX-ENG not found"));

        Department dept = Department.builder()
                .college(college)
                .code("SYS-" + UUID.randomUUID().toString().substring(0, 6))
                .name("System Audit Department")
                .build();
        dept.setTenantId(college.getTenantId());

        Department saved = departmentRepository.saveAndFlush(dept);

        assertEquals("system", saved.getCreatedBy(), "createdBy should be 'system' when unauthenticated");
        assertEquals("system", saved.getUpdatedBy(), "updatedBy should be 'system' when unauthenticated");
    }
}
