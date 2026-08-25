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
        'contract.view',
        'View Contracts',
        'Allows viewing client contracts and contract versions.',
        'contract'
    ),
    (
        gen_random_uuid(),
        'contract.create',
        'Create Contracts',
        'Allows creating client contracts.',
        'contract'
    ),
    (
        gen_random_uuid(),
        'contract.update',
        'Update Contracts',
        'Allows creating and editing contract revisions.',
        'contract'
    ),
    (
        gen_random_uuid(),
        'contract.activate',
        'Activate Contracts',
        'Allows activating contract versions.',
        'contract'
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
                 'contract.view',
                 'contract.create',
                 'contract.update',
                 'contract.activate'
    )
    ON CONFLICT DO NOTHING;