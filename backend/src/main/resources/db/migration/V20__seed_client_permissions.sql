INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES
    (
        '00000000-0000-0000-0000-000000000013',
        'client.view',
        'View Clients',
        'Allows viewing clients.',
        'client'
    ),
    (
        '00000000-0000-0000-0000-000000000014',
        'client.create',
        'Create Clients',
        'Allows creating clients.',
        'client'
    ),
    (
        '00000000-0000-0000-0000-000000000015',
        'client.update',
        'Update Clients',
        'Allows updating clients.',
        'client'
    )
    ON CONFLICT DO NOTHING;