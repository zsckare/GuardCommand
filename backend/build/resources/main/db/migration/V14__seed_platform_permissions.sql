INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES
    (
        '00000000-0000-0000-0000-000000000009',
        'platform.company.view',
        'View Companies',
        'Allows viewing companies across the GuardCommand platform.',
        'platform'
    ),
    (
        '00000000-0000-0000-0000-000000000010',
        'platform.company.create',
        'Create Companies',
        'Allows creating companies on the GuardCommand platform.',
        'platform'
    ),
    (
        '00000000-0000-0000-0000-000000000011',
        'platform.company.update',
        'Update Companies',
        'Allows updating companies on the GuardCommand platform.',
        'platform'
    );