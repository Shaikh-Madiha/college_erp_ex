-- Ensure a Campus and its owning College belong to the same Tenant.
-- This is intentionally constraint-only: conflicting existing rows cause the
-- migration to fail and must be reviewed before any data is changed.

ALTER TABLE colleges
    ADD CONSTRAINT uq_colleges_id_tenant_id UNIQUE (id, tenant_id);

ALTER TABLE campuses
    ADD CONSTRAINT fk_campuses_college_tenant
    FOREIGN KEY (college_id, tenant_id)
    REFERENCES colleges (id, tenant_id)
    ON DELETE CASCADE;
