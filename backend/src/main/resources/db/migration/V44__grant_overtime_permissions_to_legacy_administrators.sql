INSERT INTO role_permissions (
    role_id,
    permission_id
)
SELECT
    r.id,
    p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name = 'Administrator'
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