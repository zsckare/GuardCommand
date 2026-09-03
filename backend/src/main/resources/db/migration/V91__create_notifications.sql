CREATE TABLE notifications (
                               id UUID PRIMARY KEY,
                               company_id UUID NOT NULL REFERENCES companies(id),
                               employee_id UUID NOT NULL REFERENCES employees(id),
                               type_code VARCHAR(64) NOT NULL,
                               title VARCHAR(160) NOT NULL,
                               message VARCHAR(1000) NOT NULL,
                               entity_type VARCHAR(80),
                               entity_id UUID,
                               action_path VARCHAR(500),
                               metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
                               read_at TIMESTAMPTZ,
                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               CONSTRAINT chk_notifications_type_code CHECK (
                                   type_code IN (
                                                 'TIME_OFF_APPROVED',
                                                 'TIME_OFF_DENIED',
                                                 'TIME_OFF_CANCELLED',
                                                 'SHIFT_ASSIGNED',
                                                 'SHIFT_UPDATED',
                                                 'SHIFT_CANCELLED',
                                                 'COVERAGE_ASSIGNED',
                                                 'COVERAGE_UPDATED'
                                       )
                                   )
);

CREATE INDEX idx_notifications_employee_created
    ON notifications(company_id, employee_id, created_at DESC);

CREATE INDEX idx_notifications_employee_unread
    ON notifications(company_id, employee_id, created_at DESC)
    WHERE read_at IS NULL;
