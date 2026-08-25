ALTER TABLE locations
    ADD COLUMN branch_id UUID;

ALTER TABLE locations
    ADD CONSTRAINT fk_locations_branch
        FOREIGN KEY (branch_id)
            REFERENCES branches(id);

CREATE INDEX idx_locations_branch_id
    ON locations(branch_id);

CREATE INDEX idx_locations_company_branch
    ON locations(
                 company_id,
                 branch_id
        );