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
        'payroll.holiday.view',
        'View Holidays',
        'Allows viewing company holidays.',
        'payroll'
    ),
    (
        gen_random_uuid(),
        'payroll.holiday.create',
        'Create Holidays',
        'Allows creating company holidays.',
        'payroll'
    ),
    (
        gen_random_uuid(),
        'payroll.holiday.update',
        'Update Holidays',
        'Allows updating company holidays.',
        'payroll'
    )
    ON CONFLICT DO NOTHING;


INSERT INTO role_permissions (
    role_id,
    permission_id
)
SELECT
    r.id,
    p.id
FROM roles r
         CROSS JOIN permissions p
WHERE p.code IN (
                 'payroll.holiday.view',
                 'payroll.holiday.create',
                 'payroll.holiday.update'
    )
    ON CONFLICT DO NOTHING;