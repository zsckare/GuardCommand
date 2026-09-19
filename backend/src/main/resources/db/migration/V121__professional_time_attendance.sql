CREATE TABLE timekeeping_shift_reviews (
                                           id UUID PRIMARY KEY,
                                           company_id UUID NOT NULL REFERENCES companies(id),
                                           shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,
                                           status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                                           reviewed_by_employee_id UUID NULL REFERENCES employees(id),
                                           reviewed_at TIMESTAMPTZ NULL,
                                           note TEXT NULL,
                                           reopened_by_employee_id UUID NULL REFERENCES employees(id),
                                           reopened_at TIMESTAMPTZ NULL,
                                           reopen_reason TEXT NULL,
                                           updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                           CONSTRAINT uq_timekeeping_shift_review UNIQUE(company_id, shift_id),
                                           CONSTRAINT chk_timekeeping_review_status CHECK(status IN ('PENDING','APPROVED','REOPENED'))
);
CREATE INDEX idx_timekeeping_shift_reviews_company_status ON timekeeping_shift_reviews(company_id,status);

CREATE TABLE timekeeping_period_locks (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL REFERENCES companies(id),
                                          branch_id UUID NULL REFERENCES branches(id),
                                          from_date DATE NOT NULL,
                                          to_date DATE NOT NULL,
                                          reason TEXT NOT NULL,
                                          locked_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                          locked_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          CONSTRAINT chk_timekeeping_lock_range CHECK(to_date >= from_date)
);
CREATE INDEX idx_timekeeping_period_locks_scope ON timekeeping_period_locks(company_id,branch_id,from_date,to_date);

INSERT INTO permissions(id,code,name,description,module) VALUES
                                                             (gen_random_uuid(),'payroll.timekeeping.review','Review Timesheets','Approve and reopen employee Timesheets for Payroll.','payroll'),
                                                             (gen_random_uuid(),'payroll.timekeeping.lock','Lock Timekeeping Periods','Lock reviewed Timekeeping periods against further Payroll corrections.','payroll')
    ON CONFLICT(code) DO NOTHING;

INSERT INTO role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM roles r CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR','Administrator') AND p.code IN ('payroll.timekeeping.review','payroll.timekeeping.lock')
    ON CONFLICT DO NOTHING;
