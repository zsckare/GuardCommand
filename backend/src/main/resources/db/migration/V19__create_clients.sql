CREATE TABLE clients (
                         id UUID PRIMARY KEY,

                         company_id UUID NOT NULL
                             REFERENCES companies(id),

                         code VARCHAR(50) NOT NULL,
                         name VARCHAR(200) NOT NULL,

                         status VARCHAR(20) NOT NULL
                             DEFAULT 'ACTIVE',

                         contact_name VARCHAR(200),
                         contact_email VARCHAR(320),
                         contact_phone VARCHAR(50),

                         billing_email VARCHAR(320),

                         address VARCHAR(500),
                         apt_suite VARCHAR(100),

                         created_at TIMESTAMPTZ NOT NULL,
                         updated_at TIMESTAMPTZ NOT NULL,

                         CONSTRAINT chk_clients_status
                             CHECK (
                                 status IN (
                                            'ACTIVE',
                                            'INACTIVE'
                                     )
                                 ),

                         CONSTRAINT uq_clients_company_code
                             UNIQUE (
                                     company_id,
                                     code
                                 )
);

CREATE INDEX idx_clients_company_id
    ON clients(company_id);

CREATE INDEX idx_clients_company_status
    ON clients(
               company_id,
               status
        );