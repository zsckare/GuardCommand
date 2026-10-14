-- Durable audit of platform super-administrator tenant changes.
-- Auditoría persistente de cambios de tenant del administrador global.
CREATE TABLE auth_tenant_switch_audit (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES auth_sessions(id),
    employee_id UUID NOT NULL REFERENCES employees(id),
    previous_company_id UUID NOT NULL REFERENCES companies(id),
    target_company_id UUID NOT NULL REFERENCES companies(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_auth_tenant_switch_audit_employee_time
    ON auth_tenant_switch_audit(employee_id, created_at DESC);
CREATE INDEX idx_auth_tenant_switch_audit_session
    ON auth_tenant_switch_audit(session_id);
