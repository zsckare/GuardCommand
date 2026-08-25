ALTER TABLE clients
    ADD COLUMN branch_id UUID;

ALTER TABLE clients
    ADD CONSTRAINT fk_clients_branch
        FOREIGN KEY (branch_id)
            REFERENCES branches(id);

CREATE INDEX idx_clients_branch_id
    ON clients(branch_id);

CREATE INDEX idx_clients_company_branch
    ON clients(
               company_id,
               branch_id
        );