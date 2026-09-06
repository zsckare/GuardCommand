-- GuardCommand - Payroll Salary support and source snapshot hardening.
--
-- Historical source rows originally assumed every employee was HOURLY.
-- Salary payroll needs the source to snapshot the pay type/frequency without
-- inventing an hourly equivalent.
ALTER TABLE payroll_run_hour_sources
    ALTER COLUMN hourly_rate_snapshot DROP NOT NULL;

ALTER TABLE payroll_run_hour_sources
    ADD COLUMN IF NOT EXISTS pay_type_snapshot VARCHAR(20) NOT NULL DEFAULT 'HOURLY',
    ADD COLUMN IF NOT EXISTS salary_amount_snapshot NUMERIC(14,2) NULL,
    ADD COLUMN IF NOT EXISTS pay_frequency_snapshot VARCHAR(20) NULL;

UPDATE payroll_run_hour_sources
SET pay_type_snapshot = 'HOURLY'
WHERE pay_type_snapshot IS NULL OR pay_type_snapshot = '';

ALTER TABLE payroll_run_hour_sources
DROP CONSTRAINT IF EXISTS chk_payroll_hour_source_pay_type;

ALTER TABLE payroll_run_hour_sources
    ADD CONSTRAINT chk_payroll_hour_source_pay_type
        CHECK (pay_type_snapshot IN ('HOURLY', 'SALARY'));
