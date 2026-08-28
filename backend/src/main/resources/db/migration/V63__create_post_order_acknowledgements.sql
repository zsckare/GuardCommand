/*
 * Records exactly which Post Order version an employee acknowledged
 * during a specific Shift.
 */
CREATE TABLE post_order_acknowledgements (
                                             id UUID PRIMARY KEY,

                                             post_order_version_id UUID NOT NULL
                                                 REFERENCES post_order_versions(id),

                                             shift_id UUID NOT NULL
                                                 REFERENCES shifts(id),

                                             employee_id UUID NOT NULL
                                                 REFERENCES employees(id),

                                             acknowledged_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                             CONSTRAINT uq_post_order_ack_shift_version_employee
                                                 UNIQUE (
                                                         shift_id,
                                                         post_order_version_id,
                                                         employee_id
                                                     )
);

CREATE INDEX idx_post_order_ack_shift
    ON post_order_acknowledgements(shift_id);

CREATE INDEX idx_post_order_ack_version
    ON post_order_acknowledgements(post_order_version_id);
