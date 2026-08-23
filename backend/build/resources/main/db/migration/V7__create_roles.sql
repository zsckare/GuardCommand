CREATE TABLE roles (
                       id UUID PRIMARY KEY,

                       company_id UUID NOT NULL,

                       name VARCHAR(100) NOT NULL,
                       description TEXT,

                       status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',

                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                       CONSTRAINT fk_roles_company
                           FOREIGN KEY (company_id)
                               REFERENCES companies(id),

                       CONSTRAINT uq_roles_company_name
                           UNIQUE (company_id, name)
);