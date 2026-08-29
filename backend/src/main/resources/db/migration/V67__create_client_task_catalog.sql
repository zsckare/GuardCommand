/*
 * Client Task Catalog
 *
 * Catalog entries are reusable task definitions. They do not carry employee
 * completion state; operational Shift Tasks remain snapshots in shift_tasks.
 *
 * We archive definitions instead of deleting them so future Task Groups and
 * historical Shift snapshots can retain a stable source reference.
 */
CREATE TABLE client_task_catalog (
                                     id UUID PRIMARY KEY,
                                     company_id UUID NOT NULL REFERENCES companies(id),
                                     client_id UUID NOT NULL REFERENCES clients(id) ON DELETE CASCADE,

                                     name VARCHAR(200) NOT NULL,
                                     instructions TEXT,
                                     status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                                     created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                     updated_by_employee_id UUID NOT NULL REFERENCES employees(id),

                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                     CONSTRAINT chk_client_task_catalog_status
                                         CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE INDEX idx_client_task_catalog_client
    ON client_task_catalog(company_id, client_id, status, name);
