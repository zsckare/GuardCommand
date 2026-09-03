-- GuardCommand Global Audit Log.
--
-- This table is append-only. It records authenticated state-changing HTTP
-- requests across the platform without storing request bodies or secrets.

CREATE TABLE audit_log (
                           id UUID PRIMARY KEY,
    -- IDs are intentionally not foreign keys. Audit history must survive
    -- employee/company deletion without being mutated by FK cascades.
                           company_id UUID NOT NULL,
                           actor_employee_id UUID NULL,
                           actor_session_id UUID NULL,
                           action_code VARCHAR(80) NOT NULL,
                           entity_type VARCHAR(100) NOT NULL,
                           entity_id UUID NULL,
                           outcome VARCHAR(20) NOT NULL,
                           request_method VARCHAR(10) NOT NULL,
                           request_path VARCHAR(700) NOT NULL,
                           request_id VARCHAR(128) NULL,
                           response_status INTEGER NOT NULL,
                           ip_address VARCHAR(128) NULL,
                           user_agent VARCHAR(1000) NULL,
                           metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
                           before_data JSONB NULL,
                           after_data JSONB NULL,
                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                           CONSTRAINT ck_audit_log_outcome CHECK (
                               outcome IN ('SUCCESS', 'FAILURE')
                               )
);

CREATE INDEX ix_audit_log_company_created
    ON audit_log(company_id, created_at DESC, id DESC);

CREATE INDEX ix_audit_log_company_actor_created
    ON audit_log(company_id, actor_employee_id, created_at DESC);

CREATE INDEX ix_audit_log_company_entity_created
    ON audit_log(company_id, entity_type, entity_id, created_at DESC);

CREATE INDEX ix_audit_log_company_action_created
    ON audit_log(company_id, action_code, created_at DESC);

CREATE INDEX ix_audit_log_request_id
    ON audit_log(request_id)
    WHERE request_id IS NOT NULL;

-- Audit history is immutable at the database level, not only by convention.
CREATE OR REPLACE FUNCTION guardcommand_prevent_audit_log_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only and cannot be updated or deleted';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_log_append_only
    BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW
    EXECUTE FUNCTION guardcommand_prevent_audit_log_mutation();

INSERT INTO permissions (id, code, name, description, module)
VALUES (
           gen_random_uuid(),
           'audit.view',
           'View Audit Log',
           'View the company-wide immutable audit history.',
           'AUDIT'
       )
    ON CONFLICT (code) DO NOTHING;

-- Current and legacy tenant administrator role names are both supported.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.scope = 'TENANT'
  AND r.company_id IS NOT NULL
  AND r.name IN ('Administrator', 'TENANT_ADMINISTRATOR')
  AND p.code = 'audit.view'
    ON CONFLICT (role_id, permission_id) DO NOTHING;
