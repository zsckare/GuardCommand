/*
 * Creates the TENANT_ADMINISTRATOR role
 * for every existing Company.
 *
 * This role has full access to tenant-level
 * functionality, but no platform permissions.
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
WHERE NOT EXISTS (
    SELECT 1
    FROM roles r
    WHERE r.company_id = c.id
      AND r.name = 'TENANT_ADMINISTRATOR'
      AND r.scope = 'TENANT'
);


/*
 * Assign every tenant permission to the
 * TENANT_ADMINISTRATOR role.
 *
 * Platform permissions are intentionally
 * excluded.
 */
INSERT INTO role_permissions (
    role_id,
    permission_id
)
SELECT
    r.id,
    p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name = 'TENANT_ADMINISTRATOR'
  AND r.scope = 'TENANT'
  AND r.company_id IS NOT NULL
  AND p.module <> 'platform'
    ON CONFLICT DO NOTHING;