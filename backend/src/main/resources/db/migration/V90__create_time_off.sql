-- GuardCommand Time Off.
--
-- Time Off is intentionally independent from recurring Availability. Approved
-- requests may conflict with existing Shifts, but they never mutate Schedule.

CREATE TABLE time_off (
                          id UUID PRIMARY KEY,
                          company_id UUID NOT NULL REFERENCES companies(id),
                          employee_id UUID NOT NULL REFERENCES employees(id),
                          type_code VARCHAR(50) NOT NULL,
                          start_at TIMESTAMPTZ NOT NULL,
                          end_at TIMESTAMPTZ NOT NULL,
                          status VARCHAR(30) NOT NULL,
                          reason TEXT NULL,
                          review_note TEXT NULL,
                          created_by UUID NOT NULL REFERENCES employees(id),
                          reviewed_by UUID NULL REFERENCES employees(id),
                          reviewed_at TIMESTAMPTZ NULL,
                          version BIGINT NOT NULL DEFAULT 0,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                          CONSTRAINT ck_time_off_range CHECK (end_at > start_at),
                          CONSTRAINT ck_time_off_status CHECK (
                              status IN ('PENDING', 'APPROVED', 'DENIED', 'CANCELLED')
                              ),
                          CONSTRAINT ck_time_off_type CHECK (
                              type_code IN ('VACATION', 'SICK', 'PERSONAL', 'UNPAID', 'OTHER')
                              )
);

CREATE INDEX ix_timeoff_employee_start
    ON time_off(employee_id, start_at);

CREATE INDEX ix_timeoff_company_status_start
    ON time_off(company_id, status, start_at);

CREATE INDEX ix_timeoff_company_employee_range
    ON time_off(company_id, employee_id, start_at, end_at);

INSERT INTO permissions (id, code, name, description, module)
VALUES
    (gen_random_uuid(), 'timeoff.view', 'View Time Off', 'View Time Off requests within authorized scope.', 'TIME_OFF'),
    (gen_random_uuid(), 'timeoff.create', 'Create Time Off', 'Create Time Off requests.', 'TIME_OFF'),
    (gen_random_uuid(), 'timeoff.update', 'Update Time Off', 'Update pending Time Off requests.', 'TIME_OFF'),
    (gen_random_uuid(), 'timeoff.approve', 'Approve Time Off', 'Approve pending Time Off requests.', 'TIME_OFF'),
    (gen_random_uuid(), 'timeoff.deny', 'Deny Time Off', 'Deny pending Time Off requests.', 'TIME_OFF'),
    (gen_random_uuid(), 'timeoff.cancel', 'Cancel Time Off', 'Cancel pending or approved Time Off requests.', 'TIME_OFF')
    ON CONFLICT (code) DO NOTHING;

-- Every existing tenant role receives employee self-service permissions. The
-- mobile endpoints are hard-scoped to the authenticated employee, so these do
-- not grant access to another employee's requests. Administrators receive the
-- additional review permissions below.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.scope = 'TENANT'
  AND r.company_id IS NOT NULL
  AND p.code IN ('timeoff.view', 'timeoff.create', 'timeoff.cancel')
    ON CONFLICT (role_id, permission_id) DO NOTHING;

-- Existing tenant administrators receive the complete management surface.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name = 'TENANT_ADMINISTRATOR'
  AND r.scope = 'TENANT'
  AND r.company_id IS NOT NULL
  AND p.code LIKE 'timeoff.%'
    ON CONFLICT (role_id, permission_id) DO NOTHING;

-- Preserve compatibility with installations that still have the legacy
-- Administrator role from the early migrations.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name = 'Administrator'
  AND p.code LIKE 'timeoff.%'
    ON CONFLICT (role_id, permission_id) DO NOTHING;
