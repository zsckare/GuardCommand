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
        'schedule.break_type.view',
        'View Break Types',
        'Allows viewing schedule break types.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.break_type.create',
        'Create Break Types',
        'Allows creating schedule break types.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.break_type.update',
        'Update Break Types',
        'Allows updating schedule break types.',
        'SCHEDULE'
    )
    ON CONFLICT (code)
DO NOTHING;