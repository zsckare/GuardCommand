-- GuardCommand - Payroll Core
-- Builds payroll on top of persisted Shift Hours Calculation. Payroll never
-- recalculates overtime classifications independently.

CREATE TABLE employee_pay_rates (
                                    id UUID PRIMARY KEY,
                                    company_id UUID NOT NULL REFERENCES companies(id),
                                    employee_id UUID NOT NULL REFERENCES employees(id),
                                    effective_from DATE NOT NULL,
                                    effective_to DATE NULL,
                                    pay_type VARCHAR(20) NOT NULL,
                                    hourly_rate NUMERIC(12,2) NULL,
                                    salary_amount NUMERIC(14,2) NULL,
                                    pay_frequency VARCHAR(20) NULL,
                                    created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                    CONSTRAINT chk_employee_pay_rates_range CHECK (effective_to IS NULL OR effective_to >= effective_from),
                                    CONSTRAINT chk_employee_pay_rates_type CHECK (pay_type IN ('HOURLY', 'SALARY')),
                                    CONSTRAINT chk_employee_pay_rates_hourly CHECK (
                                        (pay_type = 'HOURLY' AND hourly_rate IS NOT NULL AND hourly_rate >= 0)
                                            OR pay_type <> 'HOURLY'
                                        ),
                                    CONSTRAINT chk_employee_pay_rates_salary CHECK (
                                        (pay_type = 'SALARY' AND salary_amount IS NOT NULL AND salary_amount >= 0)
                                            OR pay_type <> 'SALARY'
                                        )
);
CREATE INDEX idx_employee_pay_rates_employee_effective
    ON employee_pay_rates(company_id, employee_id, effective_from DESC);

CREATE TABLE company_payroll_settings (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL UNIQUE REFERENCES companies(id),
                                          frequency VARCHAR(20) NOT NULL DEFAULT 'WEEKLY',
                                          pay_date_offset_days INTEGER NOT NULL DEFAULT 5,
                                          active BOOLEAN NOT NULL DEFAULT TRUE,
                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          CONSTRAINT chk_company_payroll_frequency CHECK (frequency IN ('WEEKLY','BIWEEKLY','SEMIMONTHLY','MONTHLY')),
                                          CONSTRAINT chk_company_payroll_offset CHECK (pay_date_offset_days BETWEEN 0 AND 60)
);

CREATE TABLE payroll_periods (
                                 id UUID PRIMARY KEY,
                                 company_id UUID NOT NULL REFERENCES companies(id),
                                 start_date DATE NOT NULL,
                                 end_date DATE NOT NULL,
                                 pay_date DATE NOT NULL,
                                 frequency VARCHAR(20) NOT NULL,
                                 status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
                                 created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                 updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                 CONSTRAINT chk_payroll_period_range CHECK (end_date >= start_date),
                                 CONSTRAINT chk_payroll_period_frequency CHECK (frequency IN ('WEEKLY','BIWEEKLY','SEMIMONTHLY','MONTHLY')),
                                 CONSTRAINT chk_payroll_period_status CHECK (status IN ('OPEN','PROCESSING','CLOSED')),
                                 CONSTRAINT uq_payroll_period_range UNIQUE (company_id, start_date, end_date)
);
CREATE INDEX idx_payroll_periods_company_dates ON payroll_periods(company_id, start_date DESC, end_date DESC);

CREATE TABLE payroll_runs (
                              id UUID PRIMARY KEY,
                              company_id UUID NOT NULL REFERENCES companies(id),
                              payroll_period_id UUID NOT NULL REFERENCES payroll_periods(id),
                              status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
                              generated_by_employee_id UUID NOT NULL REFERENCES employees(id),
                              finalized_by_employee_id UUID NULL REFERENCES employees(id),
                              voided_by_employee_id UUID NULL REFERENCES employees(id),
                              finalized_at TIMESTAMPTZ NULL,
                              voided_at TIMESTAMPTZ NULL,
                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              CONSTRAINT chk_payroll_run_status CHECK (status IN ('DRAFT','REVIEW','FINALIZED','VOID'))
);
CREATE INDEX idx_payroll_runs_period ON payroll_runs(company_id, payroll_period_id, created_at DESC);
CREATE UNIQUE INDEX uq_payroll_runs_active_period
    ON payroll_runs(company_id, payroll_period_id)
    WHERE status <> 'VOID';

CREATE TABLE payroll_run_employees (
                                       id UUID PRIMARY KEY,
                                       company_id UUID NOT NULL REFERENCES companies(id),
                                       payroll_run_id UUID NOT NULL REFERENCES payroll_runs(id) ON DELETE CASCADE,
                                       employee_id UUID NOT NULL REFERENCES employees(id),
                                       employee_number_snapshot VARCHAR(50) NOT NULL,
                                       employee_name_snapshot VARCHAR(250) NOT NULL,
                                       pay_rate_id UUID NULL REFERENCES employee_pay_rates(id),
                                       pay_type_snapshot VARCHAR(20) NOT NULL,
                                       hourly_rate_snapshot NUMERIC(12,2) NULL,
                                       salary_amount_snapshot NUMERIC(14,2) NULL,
                                       pay_frequency_snapshot VARCHAR(20) NULL,
                                       regular_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                       overtime_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                       double_time_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                       holiday_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                       pto_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                       regular_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
                                       overtime_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
                                       double_time_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
                                       holiday_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
                                       other_earnings NUMERIC(14,2) NOT NULL DEFAULT 0,
                                       gross_pay NUMERIC(14,2) NOT NULL DEFAULT 0,
                                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                       updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                       CONSTRAINT uq_payroll_run_employee UNIQUE (payroll_run_id, employee_id)
);
CREATE INDEX idx_payroll_run_employees_run ON payroll_run_employees(payroll_run_id);

CREATE TABLE payroll_run_hour_sources (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL REFERENCES companies(id),
                                          payroll_run_employee_id UUID NOT NULL REFERENCES payroll_run_employees(id) ON DELETE CASCADE,
                                          shift_hours_calculation_period_id UUID NOT NULL REFERENCES shift_hours_calculation_period(id),
                                          shift_id UUID NOT NULL REFERENCES shifts(id),
                                          pay_rate_id UUID NOT NULL REFERENCES employee_pay_rates(id),
                                          hourly_rate_snapshot NUMERIC(12,2) NOT NULL,
                                          period_start_utc TIMESTAMPTZ NOT NULL,
                                          period_end_utc TIMESTAMPTZ NOT NULL,
                                          regular_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                          overtime_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                          double_time_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                          holiday_hours NUMERIC(10,4) NOT NULL DEFAULT 0,
                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          CONSTRAINT uq_payroll_hour_source_period UNIQUE (shift_hours_calculation_period_id)
);

CREATE TABLE payroll_adjustments (
                                     id UUID PRIMARY KEY,
                                     company_id UUID NOT NULL REFERENCES companies(id),
                                     payroll_run_employee_id UUID NOT NULL REFERENCES payroll_run_employees(id) ON DELETE CASCADE,
                                     type VARCHAR(30) NOT NULL,
                                     description VARCHAR(500) NOT NULL,
                                     amount NUMERIC(14,2) NOT NULL,
                                     created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     CONSTRAINT chk_payroll_adjustment_type CHECK (type IN ('BONUS','REIMBURSEMENT','CORRECTION','MANUAL_EARNING','DIFFERENTIAL'))
);
CREATE INDEX idx_payroll_adjustments_employee ON payroll_adjustments(payroll_run_employee_id);

INSERT INTO permissions (id, code, name, description, module) VALUES
                                                                  (gen_random_uuid(), 'payroll.rate.view', 'View Pay Rates', 'View employee pay rate history.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.rate.update', 'Manage Pay Rates', 'Create employee pay rate history entries.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.period.view', 'View Pay Periods', 'View payroll periods.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.period.create', 'Create Pay Periods', 'Create payroll periods.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.run.view', 'View Payroll Runs', 'View payroll runs and employee payroll details.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.run.create', 'Create Payroll Runs', 'Generate payroll runs from persisted shift hours.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.run.update', 'Update Payroll Runs', 'Review payroll runs and manage adjustments.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.run.finalize', 'Finalize Payroll Runs', 'Finalize or void payroll runs.', 'payroll'),
                                                                  (gen_random_uuid(), 'payroll.export', 'Export Payroll', 'Export payroll register data.', 'payroll')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code LIKE 'payroll.%'
    ON CONFLICT DO NOTHING;
