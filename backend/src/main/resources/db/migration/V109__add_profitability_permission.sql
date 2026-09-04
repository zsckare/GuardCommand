-- GuardCommand - Mobile self-service permission markers.
-- Employee-owned mobile endpoints continue to validate ownership server-side.

INSERT INTO permissions (id, code, name, description, module) VALUES
                                                                  (gen_random_uuid(), 'mobile.hours.view', 'View Own Hours', 'Allows employees to preview their own calculated hours.', 'mobile'),
                                                                  (gen_random_uuid(), 'mobile.compliance.view', 'View Own Credentials', 'Allows employees to view their own compliance credentials.', 'mobile')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('mobile.hours.view','mobile.compliance.view')
    ON CONFLICT DO NOTHING;
