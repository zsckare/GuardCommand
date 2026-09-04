-- GuardCommand - Open Shift Marketplace / Shift Swaps

CREATE TABLE open_shift_requests (
                                     id UUID PRIMARY KEY,
                                     company_id UUID NOT NULL REFERENCES companies(id),
                                     shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,
                                     employee_id UUID NOT NULL REFERENCES employees(id),
                                     status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
                                     requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     decided_by_employee_id UUID NULL REFERENCES employees(id),
                                     decided_at TIMESTAMPTZ NULL,
                                     decision_note VARCHAR(500) NULL,
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     CONSTRAINT chk_open_shift_request_status CHECK (status IN ('REQUESTED','APPROVED','REJECTED','CANCELLED','EXPIRED'))
);
CREATE UNIQUE INDEX uq_open_shift_request_active
    ON open_shift_requests(company_id, shift_id, employee_id)
    WHERE status = 'REQUESTED';
CREATE INDEX idx_open_shift_requests_shift ON open_shift_requests(company_id, shift_id, status);
CREATE INDEX idx_open_shift_requests_employee ON open_shift_requests(company_id, employee_id, requested_at DESC);

CREATE TABLE shift_swap_requests (
                                     id UUID PRIMARY KEY,
                                     company_id UUID NOT NULL REFERENCES companies(id),
                                     shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,
                                     requested_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                     proposed_employee_id UUID NULL REFERENCES employees(id),
                                     accepted_by_employee_id UUID NULL REFERENCES employees(id),
                                     status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
                                     employee_note VARCHAR(500) NULL,
                                     supervisor_note VARCHAR(500) NULL,
                                     decided_by_employee_id UUID NULL REFERENCES employees(id),
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     decided_at TIMESTAMPTZ NULL,
                                     CONSTRAINT chk_shift_swap_status CHECK (status IN ('REQUESTED','ACCEPTED','APPROVED','REJECTED','CANCELLED','EXPIRED'))
);
CREATE INDEX idx_shift_swap_company_status ON shift_swap_requests(company_id, status, created_at DESC);
CREATE INDEX idx_shift_swap_employee ON shift_swap_requests(company_id, requested_by_employee_id, created_at DESC);

INSERT INTO permissions (id, code, name, description, module) VALUES
                                                                  (gen_random_uuid(), 'schedule.open_shift.view', 'View Open Shift Requests', 'View open shift marketplace requests.', 'schedule'),
                                                                  (gen_random_uuid(), 'schedule.open_shift.approve', 'Approve Open Shift Requests', 'Approve or reject open shift requests.', 'schedule'),
                                                                  (gen_random_uuid(), 'schedule.shift_swap.view', 'View Shift Swaps', 'View employee shift swap requests.', 'schedule'),
                                                                  (gen_random_uuid(), 'schedule.shift_swap.approve', 'Approve Shift Swaps', 'Approve or reject shift swaps.', 'schedule')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('schedule.open_shift.view','schedule.open_shift.approve','schedule.shift_swap.view','schedule.shift_swap.approve')
    ON CONFLICT DO NOTHING;
