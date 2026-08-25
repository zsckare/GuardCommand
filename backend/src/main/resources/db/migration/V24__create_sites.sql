CREATE TABLE sites (
                       id UUID PRIMARY KEY,

                       company_id UUID NOT NULL
                           REFERENCES companies(id),

                       location_id UUID NOT NULL
                           REFERENCES locations(id),

                       name VARCHAR(200) NOT NULL,

                       status VARCHAR(20) NOT NULL
                           DEFAULT 'ACTIVE',

                       pay_rate NUMERIC(12, 2),
                       bill_rate NUMERIC(12, 2),

                       geofence_active BOOLEAN NOT NULL
                           DEFAULT FALSE,

                       geofence_radius NUMERIC(8, 2),

                       created_at TIMESTAMPTZ NOT NULL,
                       updated_at TIMESTAMPTZ NOT NULL,

                       CONSTRAINT chk_sites_status
                           CHECK (
                               status IN (
                                          'ACTIVE',
                                          'INACTIVE'
                                   )
                               ),

                       CONSTRAINT chk_sites_pay_rate
                           CHECK (
                               pay_rate IS NULL
                                   OR pay_rate >= 0
                               ),

                       CONSTRAINT chk_sites_bill_rate
                           CHECK (
                               bill_rate IS NULL
                                   OR bill_rate >= 0
                               ),

                       CONSTRAINT chk_sites_geofence_radius
                           CHECK (
                               (
                                   geofence_active = FALSE
                                       AND geofence_radius IS NULL
                                   )
                                   OR
                               (
                                   geofence_active = TRUE
                                       AND geofence_radius IS NOT NULL
                                       AND geofence_radius > 0
                                   )
                               )
);


-- ============================================================
-- INDEXES
-- ============================================================

CREATE INDEX idx_sites_company_id
    ON sites(company_id);

CREATE INDEX idx_sites_location_id
    ON sites(location_id);

CREATE INDEX idx_sites_company_location
    ON sites(
             company_id,
             location_id
        );

CREATE INDEX idx_sites_company_status
    ON sites(
             company_id,
             status
        );

CREATE INDEX idx_sites_location_status
    ON sites(
             location_id,
             status
        );