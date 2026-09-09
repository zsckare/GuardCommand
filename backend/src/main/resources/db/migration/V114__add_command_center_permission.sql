INSERT INTO permissions (id, code, name, description, module)
VALUES (
           gen_random_uuid(),
           'operations.command_center.view',
           'View Command Center',
           'View the operational Command Center and branch-scoped attention queues.',
           'operations'
       )
    ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.scope = 'TENANT'
  AND r.name = 'Administrator'
  AND p.code = 'operations.command_center.view'
    ON CONFLICT DO NOTHING;
