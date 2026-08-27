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
        'schedule.view',
        'View Schedule',
        'Allows viewing schedules and shifts.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.shift.create',
        'Create Shifts',
        'Allows creating schedule shifts.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.shift.update',
        'Update Shifts',
        'Allows updating schedule shifts.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.shift.cancel',
        'Cancel Shifts',
        'Allows cancelling schedule shifts.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.publish',
        'Publish Schedule',
        'Allows publishing schedule weeks.',
        'SCHEDULE'
    )
    ON CONFLICT (code)
DO NOTHING;