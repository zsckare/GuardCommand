/*
 * Bootstrap development/default Company
 * and initial Platform SUPER_ADMIN.
 *
 * No password is stored in this migration.
 *
 * The bootstrap Employee starts as PENDING
 * and completes activation through the
 * invitation flow.
 */


/*
 * ------------------------------------------------
 * Default Company
 * ------------------------------------------------
 */

INSERT INTO companies (
    id,
    name,
    slug,
    status,
    tenant_code,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    'GuardCommand',
    'guardcommand',
    'ACTIVE',
    'GUARD',
    NOW(),
    NOW()
    WHERE NOT EXISTS (
    SELECT 1
    FROM companies
    WHERE UPPER(tenant_code) = 'GUARD'
);


/*
 * ------------------------------------------------
 * TENANT_ADMINISTRATOR role
 *
 * V37 cannot create this role for the Company
 * above because V37 ran before this Company
 * existed.
 * ------------------------------------------------
 */

INSERT INTO roles (
    id,
    company_id,
    name,
    description,
    scope,
    status,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    c.id,
    'TENANT_ADMINISTRATOR',
    'Tenant administrator with full access to the company.',
    'TENANT',
    'ACTIVE',
    NOW(),
    NOW()
FROM companies c
WHERE UPPER(c.tenant_code) = 'GUARD'
  AND NOT EXISTS (
    SELECT 1
    FROM roles r
    WHERE r.company_id = c.id
      AND r.name = 'TENANT_ADMINISTRATOR'
      AND r.scope = 'TENANT'
);


/*
 * Give the default Company's
 * TENANT_ADMINISTRATOR every tenant permission.
 */

INSERT INTO role_permissions (
    role_id,
    permission_id
)
SELECT
    r.id,
    p.id
FROM roles r
         JOIN companies c
              ON c.id = r.company_id
         CROSS JOIN permissions p
WHERE UPPER(c.tenant_code) = 'GUARD'
  AND r.name = 'TENANT_ADMINISTRATOR'
  AND r.scope = 'TENANT'
  AND p.module <> 'platform'
    ON CONFLICT (
    role_id,
    permission_id
)
DO NOTHING;


/*
 * ------------------------------------------------
 * Bootstrap Platform Employee
 * ------------------------------------------------
 *
 * The Employee deliberately starts PENDING.
 * Credentials will be established through
 * accept-invitation.
 */

INSERT INTO employees (
    id,
    company_id,
    employee_number,
    first_name,
    last_name,
    email,
    phone,
    status,
    access_status,
    auth_subject,
    version,
    is_deleted,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    c.id,
    'PLATFORM-001',
    'Platform',
    'Administrator',
    'admin@guardcommand.local',
    NULL,
    'ACTIVE',
    'PENDING',
    NULL,
    0,
    FALSE,
    NOW(),
    NOW()
FROM companies c
WHERE UPPER(c.tenant_code) = 'GUARD'
  AND NOT EXISTS (
    SELECT 1
    FROM employees e
    WHERE e.company_id = c.id
      AND e.employee_number = 'PLATFORM-001'
);


/*
 * ------------------------------------------------
 * Assign PLATFORM SUPER_ADMIN
 * ------------------------------------------------
 */

INSERT INTO employee_roles (
    employee_id,
    role_id
)
SELECT
    e.id,
    r.id
FROM employees e
         JOIN companies c
              ON c.id = e.company_id
         CROSS JOIN roles r
WHERE UPPER(c.tenant_code) = 'GUARD'
  AND e.employee_number = 'PLATFORM-001'
  AND r.name = 'SUPER_ADMIN'
  AND r.scope = 'PLATFORM'
  AND r.company_id IS NULL
    ON CONFLICT (
    employee_id,
    role_id
)
DO NOTHING;


/*
 * ------------------------------------------------
 * Also make the bootstrap Employee the first
 * TENANT_ADMINISTRATOR of the default Company.
 *
 * SUPER_ADMIN remains the authority that grants
 * platform-wide access.
 * ------------------------------------------------
 */

INSERT INTO employee_roles (
    employee_id,
    role_id
)
SELECT
    e.id,
    r.id
FROM employees e
         JOIN companies c
              ON c.id = e.company_id
         JOIN roles r
              ON r.company_id = c.id
WHERE UPPER(c.tenant_code) = 'GUARD'
  AND e.employee_number = 'PLATFORM-001'
  AND r.name = 'TENANT_ADMINISTRATOR'
  AND r.scope = 'TENANT'
    ON CONFLICT (
    employee_id,
    role_id
)
DO NOTHING;