CREATE TABLE employee_credentials (
                                      employee_id UUID PRIMARY KEY,

                                      password_hash TEXT NOT NULL,

                                      email_verified_at TIMESTAMPTZ,

                                      password_changed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                      failed_login_attempts INTEGER NOT NULL DEFAULT 0,

                                      locked_until TIMESTAMPTZ,

                                      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                      CONSTRAINT fk_employee_credentials_employee
                                          FOREIGN KEY (employee_id)
                                              REFERENCES employees(id)
);

