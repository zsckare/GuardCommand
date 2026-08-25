CREATE TABLE employee_branch_access (
                                        id UUID PRIMARY KEY,

                                        company_id UUID NOT NULL
                                            REFERENCES companies(id),

                                        employee_id UUID NOT NULL
                                            REFERENCES employees(id)
                                                ON DELETE CASCADE,

                                        branch_id UUID NOT NULL
                                            REFERENCES branches(id)
                                                ON DELETE CASCADE,

                                        created_at TIMESTAMPTZ NOT NULL,

                                        CONSTRAINT uq_employee_branch_access
                                            UNIQUE (
                                                    employee_id,
                                                    branch_id
                                                )
);

CREATE INDEX idx_employee_branch_access_company_id
    ON employee_branch_access(company_id);

CREATE INDEX idx_employee_branch_access_employee_id
    ON employee_branch_access(employee_id);

CREATE INDEX idx_employee_branch_access_branch_id
    ON employee_branch_access(branch_id);