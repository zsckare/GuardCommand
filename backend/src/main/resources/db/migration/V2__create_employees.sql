CREATE TABLE employees (
                           id UUID PRIMARY KEY,

                           company_id UUID NOT NULL,

                           employee_number VARCHAR(50) NOT NULL,

                           first_name VARCHAR(100) NOT NULL,
                           last_name VARCHAR(100) NOT NULL,

                           email VARCHAR(320),
                           phone VARCHAR(50),

                           status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',

                           access_status VARCHAR(30) NOT NULL DEFAULT 'DISABLED',

                           auth_subject VARCHAR(255),

                           version BIGINT NOT NULL DEFAULT 0,

                           is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                           CONSTRAINT fk_employees_company
                               FOREIGN KEY (company_id)
                                   REFERENCES companies(id),

                           CONSTRAINT uq_employees_company_number
                               UNIQUE (company_id, employee_number)
);

CREATE UNIQUE INDEX uq_employees_auth_subject
    ON employees(auth_subject)
    WHERE auth_subject IS NOT NULL;