INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES
    (
        gen_random_uuid(),
        'payroll.overtime.view',
        'View Overtime Settings',
        'Allows viewing overtime configuration by state.',
        'payroll'
    ),
    (
        gen_random_uuid(),
        'payroll.overtime.update',
        'Update Overtime Settings',
        'Allows modifying overtime configuration by state.',
        'payroll'
    )
    ON CONFLICT (code)
DO NOTHING;


/*
 * Automatically grant the new permissions
 * to every TENANT_ADMINISTRATOR.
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
  AND p.code IN (
                 'payroll.overtime.view',
                 'payroll.overtime.update'
    )
    ON CONFLICT (
    role_id,
    permission_id
)
DO NOTHING;