/*
 * Client Patrol Templates
 *
 * Templates are reusable patrol definitions owned by a Client. They describe
 * the ordered checkpoints a guard should visit, but they do not contain any
 * Shift execution state. Operational Shift Patrol snapshots will be added in
 * a later migration so historical patrols remain stable when a template is
 * edited.
 */
CREATE TABLE client_patrol_templates (
                                         id UUID PRIMARY KEY,
                                         company_id UUID NOT NULL REFERENCES companies(id),
                                         client_id UUID NOT NULL REFERENCES clients(id) ON DELETE CASCADE,

                                         name VARCHAR(200) NOT NULL,
                                         description TEXT,
                                         status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                                         created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                         updated_by_employee_id UUID NOT NULL REFERENCES employees(id),

                                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                         updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                         CONSTRAINT chk_client_patrol_templates_status
                                             CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE INDEX idx_client_patrol_templates_client
    ON client_patrol_templates(company_id, client_id, status, name);

/*
 * Ordered checkpoints that belong to a Patrol Template.
 *
 * A checkpoint is intentionally simple in V1. Verification methods such as
 * QR, NFC, GPS, or required-photo evidence can be layered onto this record
 * later without changing the basic Template -> Checkpoint relationship.
 */
CREATE TABLE client_patrol_template_checkpoints (
                                                    id UUID PRIMARY KEY,
                                                    company_id UUID NOT NULL REFERENCES companies(id),
                                                    patrol_template_id UUID NOT NULL
                                                        REFERENCES client_patrol_templates(id) ON DELETE CASCADE,

                                                    name VARCHAR(200) NOT NULL,
                                                    instructions TEXT,
                                                    sort_order INTEGER NOT NULL DEFAULT 0,
                                                    required BOOLEAN NOT NULL DEFAULT TRUE,

                                                    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_client_patrol_template_checkpoints_template
    ON client_patrol_template_checkpoints(
                                          company_id,
                                          patrol_template_id,
                                          sort_order
        );

/*
 * Location/Site scopes used to recommend Patrol Templates when a Shift is
 * being created or edited.
 *
 * site_id = NULL means the template applies to every Site at the Location.
 */
CREATE TABLE client_patrol_template_assignments (
                                                    id UUID PRIMARY KEY,
                                                    company_id UUID NOT NULL REFERENCES companies(id),
                                                    client_id UUID NOT NULL REFERENCES clients(id) ON DELETE CASCADE,
                                                    patrol_template_id UUID NOT NULL
                                                        REFERENCES client_patrol_templates(id) ON DELETE CASCADE,

                                                    location_id UUID NOT NULL REFERENCES locations(id) ON DELETE CASCADE,
                                                    site_id UUID REFERENCES sites(id) ON DELETE CASCADE,

                                                    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_client_patrol_template_assignments_template
    ON client_patrol_template_assignments(patrol_template_id);

CREATE INDEX idx_client_patrol_template_assignments_location_site
    ON client_patrol_template_assignments(company_id, location_id, site_id);

/*
 * PostgreSQL considers NULL values distinct in a normal UNIQUE constraint.
 * This expression index also prevents duplicate Location-wide assignments.
 */
CREATE UNIQUE INDEX uq_client_patrol_template_assignment_scope
    ON client_patrol_template_assignments(
                                          patrol_template_id,
                                          location_id,
                                          COALESCE(
            site_id,
            '00000000-0000-0000-0000-000000000000'::uuid
        )
        );
