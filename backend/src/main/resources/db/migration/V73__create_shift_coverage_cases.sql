CREATE TABLE shift_coverage_cases
(
    id UUID PRIMARY KEY,

    company_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    shift_id UUID NOT NULL,

    reason VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL,

    original_employee_id UUID NULL,
    replacement_employee_id UUID NULL,

    opened_at TIMESTAMPTZ NOT NULL,
    opened_by_employee_id UUID NOT NULL,

    covered_at TIMESTAMPTZ NULL,
    covered_by_employee_id UUID NULL,

    cancelled_at TIMESTAMPTZ NULL,
    cancelled_by_employee_id UUID NULL,

    notes TEXT NULL,

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_shift_coverage_cases_company
        FOREIGN KEY (company_id)
            REFERENCES companies(id),

    CONSTRAINT fk_shift_coverage_cases_branch
        FOREIGN KEY (branch_id)
            REFERENCES branches(id),

    CONSTRAINT fk_shift_coverage_cases_shift
        FOREIGN KEY (shift_id)
            REFERENCES shifts(id),

    CONSTRAINT fk_shift_coverage_cases_original_employee
        FOREIGN KEY (original_employee_id)
            REFERENCES employees(id),

    CONSTRAINT fk_shift_coverage_cases_replacement_employee
        FOREIGN KEY (replacement_employee_id)
            REFERENCES employees(id),

    CONSTRAINT fk_shift_coverage_cases_opened_by
        FOREIGN KEY (opened_by_employee_id)
            REFERENCES employees(id),

    CONSTRAINT fk_shift_coverage_cases_covered_by
        FOREIGN KEY (covered_by_employee_id)
            REFERENCES employees(id),

    CONSTRAINT fk_shift_coverage_cases_cancelled_by
        FOREIGN KEY (cancelled_by_employee_id)
            REFERENCES employees(id),

    CONSTRAINT chk_shift_coverage_cases_reason
        CHECK (
            reason IN (
                       'UNASSIGNED',
                       'CALL_OUT',
                       'REPLACEMENT_REQUIRED'
                )
            ),

    CONSTRAINT chk_shift_coverage_cases_status
        CHECK (
            status IN (
                       'OPEN',
                       'COVERED',
                       'CANCELLED'
                )
            )
);

CREATE INDEX idx_shift_coverage_cases_company_status
    ON shift_coverage_cases (
                             company_id,
                             status
        );

CREATE INDEX idx_shift_coverage_cases_branch_status
    ON shift_coverage_cases (
                             company_id,
                             branch_id,
                             status
        );

CREATE INDEX idx_shift_coverage_cases_shift
    ON shift_coverage_cases (
                             company_id,
                             shift_id
        );

CREATE INDEX idx_shift_coverage_cases_original_employee
    ON shift_coverage_cases (
                             company_id,
                             original_employee_id
        );

CREATE INDEX idx_shift_coverage_cases_replacement_employee
    ON shift_coverage_cases (
                             company_id,
                             replacement_employee_id
        );

/*
 * A Shift may have historical Coverage Cases, but only one unresolved
 * Coverage Case may exist at a time.
 */
CREATE UNIQUE INDEX uq_shift_coverage_cases_open_shift
    ON shift_coverage_cases (
                             company_id,
                             shift_id
        )
    WHERE status = 'OPEN';