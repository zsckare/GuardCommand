CREATE TABLE auth_sessions (
                               id UUID PRIMARY KEY,

                               employee_id UUID NOT NULL,

                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               expires_at TIMESTAMPTZ NOT NULL,
                               last_used_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                               revoked_at TIMESTAMPTZ,

                               ip_address VARCHAR(64),
                               user_agent TEXT,

                               CONSTRAINT fk_auth_sessions_employee
                                   FOREIGN KEY (employee_id)
                                       REFERENCES employees(id)
);

CREATE INDEX idx_auth_sessions_employee
    ON auth_sessions(employee_id);

CREATE INDEX idx_auth_sessions_active
    ON auth_sessions(employee_id, expires_at)
    WHERE revoked_at IS NULL;