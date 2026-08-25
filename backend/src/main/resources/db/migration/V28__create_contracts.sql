CREATE TABLE contracts (
                           id UUID PRIMARY KEY,

                           company_id UUID NOT NULL
                               REFERENCES companies(id),

                           client_id UUID NOT NULL
                               REFERENCES clients(id),

                           contract_number VARCHAR(100) NOT NULL,

                           name VARCHAR(200) NOT NULL,

                           created_at TIMESTAMPTZ NOT NULL,
                           updated_at TIMESTAMPTZ NOT NULL,

                           CONSTRAINT uq_contracts_company_number
                               UNIQUE (
                                       company_id,
                                       contract_number
                                   )
);


CREATE TABLE contract_versions (
                                   id UUID PRIMARY KEY,

                                   company_id UUID NOT NULL
                                       REFERENCES companies(id),

                                   contract_id UUID NOT NULL
                                       REFERENCES contracts(id),

                                   version INTEGER NOT NULL,

                                   status VARCHAR(20) NOT NULL
                                       DEFAULT 'DRAFT',

                                   invoice_generation_frequency
                                       VARCHAR(30) NOT NULL,

                                   invoice_generation_mode
                                       VARCHAR(30) NOT NULL,

                                   allow_early_check_in BOOLEAN NOT NULL
                                       DEFAULT FALSE,

                                   overtime_multiplier NUMERIC(6, 2)
                                       NOT NULL
                                       DEFAULT 1.00,

                                   double_time_multiplier NUMERIC(6, 2)
                                       NOT NULL
                                       DEFAULT 1.00,

                                   effective_date DATE,

                                   created_at TIMESTAMPTZ NOT NULL,
                                   updated_at TIMESTAMPTZ NOT NULL,

                                   CONSTRAINT chk_contract_versions_version
                                       CHECK (
                                           version > 0
                                           ),

                                   CONSTRAINT chk_contract_versions_status
                                       CHECK (
                                           status IN (
                                                      'DRAFT',
                                                      'ACTIVE',
                                                      'SUPERSEDED'
                                               )
                                           ),

                                   CONSTRAINT chk_contract_versions_invoice_frequency
                                       CHECK (
                                           invoice_generation_frequency IN (
                                                                            'WEEKLY',
                                                                            'BIWEEKLY',
                                                                            'MONTHLY'
                                               )
                                           ),

                                   CONSTRAINT chk_contract_versions_invoice_mode
                                       CHECK (
                                           invoice_generation_mode IN (
                                                                       'SINGLE_SITE',
                                                                       'COMBINED_BY_CLIENT'
                                               )
                                           ),

                                   CONSTRAINT chk_contract_versions_overtime_multiplier
                                       CHECK (
                                           overtime_multiplier >= 1
                                           ),

                                   CONSTRAINT chk_contract_versions_double_time_multiplier
                                       CHECK (
                                           double_time_multiplier >= 1
                                           ),

                                   CONSTRAINT uq_contract_versions_contract_version
                                       UNIQUE (
                                               contract_id,
                                               version
                                           )
);


CREATE TABLE contract_holidays (
                                   id UUID PRIMARY KEY,

                                   company_id UUID NOT NULL
                                       REFERENCES companies(id),

                                   contract_version_id UUID NOT NULL
                                       REFERENCES contract_versions(id),

                                   holiday_id UUID NOT NULL
                                       REFERENCES holidays(id),

                                   rate_type VARCHAR(20) NOT NULL
                                       DEFAULT 'HOLIDAY',

                                   created_at TIMESTAMPTZ NOT NULL,
                                   updated_at TIMESTAMPTZ NOT NULL,

                                   CONSTRAINT chk_contract_holidays_rate_type
                                       CHECK (
                                           rate_type IN (
                                                         'HOLIDAY',
                                                         'REGULAR'
                                               )
                                           ),

                                   CONSTRAINT uq_contract_holidays_version_holiday
                                       UNIQUE (
                                               contract_version_id,
                                               holiday_id
                                           )
);


-- ============================================================
-- INDEXES
-- ============================================================

CREATE INDEX idx_contracts_company_id
    ON contracts(company_id);

CREATE INDEX idx_contracts_client_id
    ON contracts(client_id);

CREATE INDEX idx_contracts_company_client
    ON contracts(
                 company_id,
                 client_id
        );


CREATE INDEX idx_contract_versions_company_id
    ON contract_versions(company_id);

CREATE INDEX idx_contract_versions_contract_id
    ON contract_versions(contract_id);

CREATE INDEX idx_contract_versions_contract_status
    ON contract_versions(
                         contract_id,
                         status
        );


CREATE INDEX idx_contract_holidays_company_id
    ON contract_holidays(company_id);

CREATE INDEX idx_contract_holidays_version_id
    ON contract_holidays(
                         contract_version_id
        );

CREATE INDEX idx_contract_holidays_holiday_id
    ON contract_holidays(
                         holiday_id
        );

CREATE UNIQUE INDEX uq_contract_versions_one_active
    ON contract_versions(
                         contract_id
        )
    WHERE status = 'ACTIVE';