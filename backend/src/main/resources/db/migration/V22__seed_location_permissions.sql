INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES
    (
        '00000000-0000-0000-0000-000000000016',
        'location.view',
        'View Locations',
        'Allows viewing client locations.',
        'location'
    ),
    (
        '00000000-0000-0000-0000-000000000017',
        'location.create',
        'Create Locations',
        'Allows creating client locations.',
        'location'
    ),
    (
        '00000000-0000-0000-0000-000000000018',
        'location.update',
        'Update Locations',
        'Allows updating client locations.',
        'location'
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
WHERE r.scope = 'TENANT'
  AND r.name = 'Administrator'
  AND p.code IN (
                 'location.view',
                 'location.create',
                 'location.update'
    )
    ON CONFLICT DO NOTHING;