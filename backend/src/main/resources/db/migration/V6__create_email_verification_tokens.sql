CREATE TABLE email_verification_tokens (
                                           id UUID PRIMARY KEY,

                                           employee_id UUID NOT NULL,

                                           token_hash VARCHAR(128) NOT NULL,

                                           expires_at TIMESTAMPTZ NOT NULL,

                                           used_at TIMESTAMPTZ,

                                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                           CONSTRAINT fk_email_verification_employee
                                               FOREIGN KEY (employee_id)
                                                   REFERENCES employees(id),

                                           CONSTRAINT uq_email_verification_token_hash
                                               UNIQUE (token_hash)
);

CREATE INDEX idx_email_verification_employee
    ON email_verification_tokens(employee_id);

CREATE INDEX idx_email_verification_active
    ON email_verification_tokens(employee_id, expires_at)
    WHERE used_at IS NULL;