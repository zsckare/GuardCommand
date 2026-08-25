INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES
    (
        '00000000-0000-0000-0000-000000000019',
        'site.view',
        'View Sites',
        'Allows viewing sites.',
        'site'
    ),
    (
        '00000000-0000-0000-0000-000000000020',
        'site.create',
        'Create Sites',
        'Allows creating sites.',
        'site'
    ),
    (
        '00000000-0000-0000-0000-000000000021',
        'site.update',
        'Update Sites',
        'Allows updating sites.',
        'site'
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
                 'site.view',
                 'site.create',
                 'site.update'
    )
    ON CONFLICT DO NOTHING;