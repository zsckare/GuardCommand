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
        'schedule.shift.view',
        'View Schedule Shifts',
        'Allows viewing schedule shifts.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.shift.create',
        'Create Schedule Shifts',
        'Allows creating schedule shifts.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.shift.update',
        'Update Schedule Shifts',
        'Allows updating schedule shifts.',
        'SCHEDULE'
    ),
    (
        gen_random_uuid(),
        'schedule.shift.cancel',
        'Cancel Schedule Shifts',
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


/*
 * Grant Schedule permissions to all existing
 * TENANT_ADMINISTRATOR roles.
 */
INSERT INTO role_permissions (
    role_id,
    permission_id
)
SELECT
    r.id,
    p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name = 'TENANT_ADMINISTRATOR'
  AND r.scope = 'TENANT'
  AND r.company_id IS NOT NULL
  AND p.code IN (
                 'schedule.shift.view',
                 'schedule.shift.create',
                 'schedule.shift.update',
                 'schedule.shift.cancel',
                 'schedule.publish'
    )
    ON CONFLICT (
    role_id,
    permission_id
)
DO NOTHING;