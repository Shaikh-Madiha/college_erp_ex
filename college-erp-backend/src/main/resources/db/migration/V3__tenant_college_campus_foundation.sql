-- Tenant -> College -> Campus foundation.
-- Existing tenant_id values are retained as tenant identifiers; no records are deleted.

CREATE TABLE tenants (
    tenant_id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Preserve every existing identifier as a Tenant record before adding references.
INSERT INTO tenants (tenant_id)
SELECT 'default'
UNION SELECT tenant_id FROM roles WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM permissions WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM users WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM refresh_tokens WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM colleges WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM campuses WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM departments WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM programs WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM branches WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM academic_years WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM semesters WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM sections WHERE tenant_id IS NOT NULL
UNION SELECT tenant_id FROM rooms WHERE tenant_id IS NOT NULL;

-- A College must belong to exactly one Tenant. Stop without guessing if existing
-- College records do not have a tenant identifier.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM colleges WHERE tenant_id IS NULL) THEN
        RAISE EXCEPTION 'Cannot establish Tenant -> College: colleges.tenant_id contains NULL values';
    END IF;
END $$;

ALTER TABLE colleges ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE colleges
    ADD CONSTRAINT fk_colleges_tenant
    FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);

-- Retain referential integrity for existing tenant identifiers on other
-- tenant-bearing tables without changing their nullable semantics.
ALTER TABLE roles ADD CONSTRAINT fk_roles_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE permissions ADD CONSTRAINT fk_permissions_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE users ADD CONSTRAINT fk_users_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE refresh_tokens ADD CONSTRAINT fk_refresh_tokens_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE campuses ADD CONSTRAINT fk_campuses_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE departments ADD CONSTRAINT fk_departments_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE programs ADD CONSTRAINT fk_programs_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE branches ADD CONSTRAINT fk_branches_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE academic_years ADD CONSTRAINT fk_academic_years_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE semesters ADD CONSTRAINT fk_semesters_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE sections ADD CONSTRAINT fk_sections_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
ALTER TABLE rooms ADD CONSTRAINT fk_rooms_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);
