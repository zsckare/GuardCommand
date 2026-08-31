-- Timekeeping correction permissions and immutable audit tables.
--
-- Current Payroll/Billing clock state remains on shifts.
-- These tables preserve every administrative correction independently.

-- Existing Timekeeping read permission now covers the complete review view.
UPDATE permissions
SET description =
        'View employee attendance, payroll time, and billing time records.'
WHERE code = 'payroll.timekeeping.view';

INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES
    (
        '5e7fa8b4-7397-4f25-9f38-e2bcdf0500f1',
        'payroll.timekeeping.update',
        'Update Payroll Time',
        'Correct payroll clock in and clock out values for employee shifts.',
        'payroll'
    ),
    (
        'b0a68539-d43b-496c-8d16-1a5af6365b0d',
        'billing.timekeeping.update',
        'Update Billing Time',
        'Correct billing clock in and clock out values for employee shifts.',
        'billing'
    )
    ON CONFLICT (code) DO NOTHING;

CREATE TABLE payroll_time_corrections (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL,
                                          branch_id UUID NOT NULL,
                                          shift_id UUID NOT NULL,
                                          employee_id UUID NOT NULL,

                                          previous_payroll_clock_in_utc TIMESTAMPTZ NULL,
                                          previous_payroll_clock_out_utc TIMESTAMPTZ NULL,

                                          new_payroll_clock_in_utc TIMESTAMPTZ NOT NULL,
                                          new_payroll_clock_out_utc TIMESTAMPTZ NOT NULL,

                                          reason TEXT NOT NULL,

                                          performed_by_employee_id UUID NOT NULL,
                                          recorded_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_payroll_time_corrections_company_shift
    ON payroll_time_corrections (
                                 company_id,
                                 shift_id,
                                 recorded_at
        );

CREATE INDEX idx_payroll_time_corrections_company_employee
    ON payroll_time_corrections (
                                 company_id,
                                 employee_id,
                                 recorded_at
        );

CREATE TABLE billing_time_corrections (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL,
                                          branch_id UUID NOT NULL,
                                          shift_id UUID NOT NULL,
                                          employee_id UUID NOT NULL,

                                          previous_billing_clock_in_utc TIMESTAMPTZ NULL,
                                          previous_billing_clock_out_utc TIMESTAMPTZ NULL,

                                          new_billing_clock_in_utc TIMESTAMPTZ NOT NULL,
                                          new_billing_clock_out_utc TIMESTAMPTZ NOT NULL,

                                          reason TEXT NOT NULL,

                                          performed_by_employee_id UUID NOT NULL,
                                          recorded_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_billing_time_corrections_company_shift
    ON billing_time_corrections (
                                 company_id,
                                 shift_id,
                                 recorded_at
        );

CREATE INDEX idx_billing_time_corrections_company_employee
    ON billing_time_corrections (
                                 company_id,
                                 employee_id,
                                 recorded_at
        );
