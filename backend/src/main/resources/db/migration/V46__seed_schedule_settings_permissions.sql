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
        'schedule.settings.view',
        'View Schedule Settings',
        'Allows viewing company schedule settings.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.settings.update',
        'Update Schedule Settings',
        'Allows updating company schedule settings.',
        'SCHEDULE'
    )
    ON CONFLICT (code)
DO NOTHING;