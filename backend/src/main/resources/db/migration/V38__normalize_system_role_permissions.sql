/*
 * Normalize system role permissions.
 *
 * TENANT_ADMINISTRATOR:
 *   - must have every tenant permission.
 *
 * PLATFORM roles:
 *   - must not inherit tenant permissions
 *     accidentally from historical migrations.
 */


/*
 * Ensure every TENANT_ADMINISTRATOR
 * has every non-platform permission.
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
  AND p.module <> 'platform'
    ON CONFLICT (role_id, permission_id)
DO NOTHING;


/*
 * Remove tenant permissions accidentally
 * assigned to PLATFORM roles.
 *
 * PLATFORM permissions are identified
 * through the platform module.
 */
DELETE FROM role_permissions rp
    USING roles r, permissions p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.scope = 'PLATFORM'
  AND p.module <> 'platform';