INSERT INTO roles (
    id,
    company_id,
    name,
    description,
    scope,
    status,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    NULL,
    'SUPER_ADMIN',
    'Platform administrator with unrestricted access.',
    'PLATFORM',
    'ACTIVE',
    NOW(),
    NOW()
    WHERE NOT EXISTS (
    SELECT 1
    FROM roles
    WHERE name = 'SUPER_ADMIN'
      AND scope = 'PLATFORM'
      AND company_id IS NULL
);