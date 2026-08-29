/*
 * Operational Shift Patrol snapshots.
 *
 * A Patrol Template is reusable configuration. Assigning it to a Shift creates
 * a stable snapshot here so later Template edits never rewrite historical or
 * already scheduled guard work.
 */
CREATE TABLE shift_patrols (
                               id UUID PRIMARY KEY,
                               company_id UUID NOT NULL REFERENCES companies(id),
                               shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,

                               source_patrol_template_id UUID NOT NULL
                                   REFERENCES client_patrol_templates(id),

                               name VARCHAR(200) NOT NULL,
                               description TEXT,

    /*
     * Optional planned execution time. We store an absolute timestamp because
     * operational due/late calculations must be unambiguous across timezones.
     */
                               scheduled_at TIMESTAMPTZ,

                               status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                               started_at TIMESTAMPTZ,
                               completed_at TIMESTAMPTZ,

                               assigned_by_employee_id UUID NOT NULL REFERENCES employees(id),
                               assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                               CONSTRAINT chk_shift_patrols_status
                                   CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED')),

    /*
     * V1 allows one assignment of each Template per Shift.
     * If GuardCommand later supports the same tour multiple times per Shift,
     * this can evolve to instance-based scheduling without changing snapshots.
     */
                               CONSTRAINT uq_shift_patrol_template
                                   UNIQUE (shift_id, source_patrol_template_id)
);

CREATE INDEX idx_shift_patrols_shift
    ON shift_patrols(company_id, shift_id, scheduled_at);

CREATE INDEX idx_shift_patrols_status
    ON shift_patrols(company_id, status, scheduled_at);


/*
 * Snapshot checkpoints belonging to one operational Shift Patrol.
 *
 * source_checkpoint_id is provenance only. Name/instructions/required/order are
 * copied so Template changes never affect the assigned patrol.
 */
CREATE TABLE shift_patrol_checkpoints (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL REFERENCES companies(id),
                                          shift_patrol_id UUID NOT NULL
                                              REFERENCES shift_patrols(id) ON DELETE CASCADE,

                                          source_checkpoint_id UUID
                                              REFERENCES client_patrol_template_checkpoints(id) ON DELETE SET NULL,

                                          name VARCHAR(200) NOT NULL,
                                          instructions TEXT,
                                          sort_order INTEGER NOT NULL DEFAULT 0,
                                          required BOOLEAN NOT NULL DEFAULT TRUE,

                                          status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                                          completed_at TIMESTAMPTZ,
                                          completed_by_employee_id UUID REFERENCES employees(id),

                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                          CONSTRAINT chk_shift_patrol_checkpoint_status
                                              CHECK (status IN ('PENDING', 'COMPLETED'))
);

CREATE INDEX idx_shift_patrol_checkpoints_patrol
    ON shift_patrol_checkpoints(
                                company_id,
                                shift_patrol_id,
                                sort_order
        );
