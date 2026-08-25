CREATE TABLE holidays (
                          id UUID PRIMARY KEY,

                          company_id UUID NOT NULL
                              REFERENCES companies(id),

                          name VARCHAR(150) NOT NULL,

                          date DATE NOT NULL,

                          year INTEGER NOT NULL,

                          active BOOLEAN NOT NULL
                              DEFAULT TRUE,

                          created_at TIMESTAMPTZ NOT NULL,

                          updated_at TIMESTAMPTZ NOT NULL,

                          CONSTRAINT chk_holidays_year
                              CHECK (
                                  year >= 1900
                                  AND year <= 9999
),

    CONSTRAINT chk_holidays_year_matches_date
        CHECK (
            year = EXTRACT(YEAR FROM date)
        ),

    CONSTRAINT uq_holidays_company_date_name
        UNIQUE (
            company_id,
            date,
            name
        )
);


-- ============================================================
-- Indexes
-- ============================================================

-- Tenant-scoped lookups.
CREATE INDEX idx_holidays_company_id
    ON holidays (
                 company_id
        );


-- Primary index for the Holidays screen.
-- Supports:
-- WHERE company_id = ?
--   AND year = ?
CREATE INDEX idx_holidays_company_year
    ON holidays (
                 company_id,
                 year
        );


-- Supports filtering active/inactive holidays
-- for a specific company and year.
CREATE INDEX idx_holidays_company_year_active
    ON holidays (
                 company_id,
                 year,
                 active
        );


-- Useful for date lookups and eventually payroll calculations.
CREATE INDEX idx_holidays_company_date
    ON holidays (
                 company_id,
                 date
        );