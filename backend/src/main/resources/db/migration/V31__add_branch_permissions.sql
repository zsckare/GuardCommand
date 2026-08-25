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
        'branch.view',
        'View Branches',
        'Allows viewing company branches.',
        'branch'
    ),
    (
        gen_random_uuid(),
        'branch.create',
        'Create Branches',
        'Allows creating company branches.',
        'branch'
    ),
    (
        gen_random_uuid(),
        'branch.update',
        'Update Branches',
        'Allows updating company branches.',
        'branch'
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
                 'branch.view',
                 'branch.create',
                 'branch.update'
    )
    ON CONFLICT DO NOTHING;