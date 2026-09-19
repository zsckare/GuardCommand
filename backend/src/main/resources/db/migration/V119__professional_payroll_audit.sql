-- GuardCommand - Professional Payroll V1 lifecycle audit hardening.
ALTER TABLE payroll_runs
    ADD COLUMN IF NOT EXISTS reviewed_by_employee_id UUID NULL REFERENCES employees(id),
    ADD COLUMN IF NOT EXISTS reviewed_at TIMESTAMPTZ NULL,
    ADD COLUMN IF NOT EXISTS void_reason VARCHAR(1000) NULL;

CREATE INDEX IF NOT EXISTS idx_payroll_runs_reviewed_by
    ON payroll_runs(company_id, reviewed_by_employee_id)
    WHERE reviewed_by_employee_id IS NOT NULL;

-- Existing REVIEW rows predate explicit review auditing. Leave actor/date null rather
-- than manufacturing historical audit data.
