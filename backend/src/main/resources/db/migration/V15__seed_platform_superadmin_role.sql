INSERT INTO roles (
    id,
    company_id,
    name,
    scope,
    description,
    status,
    created_at,
    updated_at
)
VALUES (
           '10000000-0000-0000-0000-000000000001',
           NULL,
           'PlatformSuperAdmin',
           'PLATFORM',
           'Full administrative access to the GuardCommand platform.',
           'ACTIVE',
           NOW(),
           NOW()
       );