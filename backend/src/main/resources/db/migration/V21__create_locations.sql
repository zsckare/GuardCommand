CREATE TABLE locations (
                           id UUID PRIMARY KEY,

                           company_id UUID NOT NULL
                               REFERENCES companies(id),

                           client_id UUID NOT NULL
                               REFERENCES clients(id),

                           name VARCHAR(200) NOT NULL,

                           address_line_1 VARCHAR(300),
                           address_line_2 VARCHAR(300),
                           city VARCHAR(150),
                           state VARCHAR(150),
                           postal_code VARCHAR(30),
                           country VARCHAR(100),
                           timezone VARCHAR(100),

                           status VARCHAR(20) NOT NULL
                               DEFAULT 'ACTIVE',

                           pay_rate NUMERIC(12, 2),
                           bill_rate NUMERIC(12, 2),

                           supervisor_employee_id UUID
                               REFERENCES employees(id),

                           geofence_active BOOLEAN NOT NULL
                               DEFAULT FALSE,

                           geofence_radius INTEGER,

                           created_at TIMESTAMPTZ NOT NULL,
                           updated_at TIMESTAMPTZ NOT NULL,

                           CONSTRAINT chk_locations_status
                               CHECK (
                                   status IN (
                                              'ACTIVE',
                                              'INACTIVE'
                                       )
                                   ),

                           CONSTRAINT chk_locations_pay_rate
                               CHECK (
                                   pay_rate IS NULL
                                       OR pay_rate >= 0
                                   ),

                           CONSTRAINT chk_locations_bill_rate
                               CHECK (
                                   bill_rate IS NULL
                                       OR bill_rate >= 0
                                   ),

                           CONSTRAINT chk_locations_geofence_radius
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

-- Tenant-scoped queries:
-- WHERE company_id = ?
CREATE INDEX idx_locations_company_id
    ON locations(company_id);


-- Client detail -> locations:
-- WHERE client_id = ?
CREATE INDEX idx_locations_client_id
    ON locations(client_id);


-- Tenant-safe client location queries:
-- WHERE company_id = ?
--   AND client_id = ?
CREATE INDEX idx_locations_company_client
    ON locations(
                 company_id,
                 client_id
        );


-- Queries by supervisor:
-- WHERE supervisor_employee_id = ?
CREATE INDEX idx_locations_supervisor_employee_id
    ON locations(
                 supervisor_employee_id
        );


-- Active/inactive locations within a company:
-- WHERE company_id = ?
--   AND status = ?
CREATE INDEX idx_locations_company_status
    ON locations(
                 company_id,
                 status
        );


-- Active/inactive locations for a specific client:
-- WHERE client_id = ?
--   AND status = ?
CREATE INDEX idx_locations_client_status
    ON locations(
                 client_id,
                 status
        );