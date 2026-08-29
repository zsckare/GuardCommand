/*
 * Reusable Client Task Groups.
 *
 * A group combines Task Catalog definitions into an ordered checklist.
 * Assignments make the group applicable to a Location or a specific Site.
 */
CREATE TABLE client_task_groups (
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

                                    CONSTRAINT chk_client_task_groups_status
                                        CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE INDEX idx_client_task_groups_client
    ON client_task_groups(company_id, client_id, status, name);

CREATE TABLE client_task_group_items (
                                         id UUID PRIMARY KEY,
                                         company_id UUID NOT NULL REFERENCES companies(id),
                                         task_group_id UUID NOT NULL REFERENCES client_task_groups(id) ON DELETE CASCADE,
                                         task_catalog_id UUID NOT NULL REFERENCES client_task_catalog(id),

                                         sort_order INTEGER NOT NULL DEFAULT 0,
                                         due_offset_minutes INTEGER,
                                         required BOOLEAN NOT NULL DEFAULT TRUE,

                                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                         CONSTRAINT uq_client_task_group_item
                                             UNIQUE (task_group_id, task_catalog_id),

                                         CONSTRAINT chk_client_task_group_due_offset
                                             CHECK (
                                                 due_offset_minutes IS NULL OR
                                                 due_offset_minutes >= 0
                                                 )
);

CREATE INDEX idx_client_task_group_items_group
    ON client_task_group_items(task_group_id, sort_order);

CREATE TABLE client_task_group_assignments (
                                               id UUID PRIMARY KEY,
                                               company_id UUID NOT NULL REFERENCES companies(id),
                                               client_id UUID NOT NULL REFERENCES clients(id) ON DELETE CASCADE,
                                               task_group_id UUID NOT NULL REFERENCES client_task_groups(id) ON DELETE CASCADE,

                                               location_id UUID NOT NULL REFERENCES locations(id) ON DELETE CASCADE,
                                               site_id UUID REFERENCES sites(id) ON DELETE CASCADE,

                                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_client_task_group_assignments_group
    ON client_task_group_assignments(task_group_id);

CREATE INDEX idx_client_task_group_assignments_location_site
    ON client_task_group_assignments(company_id, location_id, site_id);

/*
 * PostgreSQL treats NULL values as distinct in a normal UNIQUE constraint.
 * This expression index prevents duplicate "all sites at this location"
 * assignments while still allowing separate Site-specific assignments.
 */
CREATE UNIQUE INDEX uq_client_task_group_assignment_scope
    ON client_task_group_assignments(
                                     task_group_id,
                                     location_id,
                                     COALESCE(
            site_id,
            '00000000-0000-0000-0000-000000000000'::uuid
        )
        );
