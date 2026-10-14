-- Keep the employee's home tenant separate from the operational tenant.
-- Mantiene separado el tenant original del empleado y el tenant operativo.
-- NULL preserves existing sessions until the tenant-switch flow is enabled.
ALTER TABLE auth_sessions
    ADD COLUMN active_company_id UUID NULL;

ALTER TABLE auth_sessions
    ADD CONSTRAINT fk_auth_sessions_active_company
    FOREIGN KEY (active_company_id) REFERENCES companies(id);

CREATE INDEX idx_auth_sessions_active_company
    ON auth_sessions(active_company_id)
    WHERE active_company_id IS NOT NULL AND revoked_at IS NULL;
