CREATE TABLE branches (
                          id UUID PRIMARY KEY,

                          company_id UUID NOT NULL
                              REFERENCES companies(id),

                          code VARCHAR(50) NOT NULL,

                          name VARCHAR(200) NOT NULL,

                          created_at TIMESTAMPTZ NOT NULL,
                          updated_at TIMESTAMPTZ NOT NULL,

                          CONSTRAINT uq_branches_company_code
                              UNIQUE (
                                      company_id,
                                      code
                                  )
);

CREATE INDEX idx_branches_company_id
    ON branches(company_id);

CREATE INDEX idx_branches_company_name
    ON branches(
                company_id,
                name
        );