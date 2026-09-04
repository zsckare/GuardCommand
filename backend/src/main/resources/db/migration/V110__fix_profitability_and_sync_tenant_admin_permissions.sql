INSERT INTO permissions (
    id,
    code,
    name,
    description,
    module
)
VALUES (
           gen_random_uuid(),
           'analytics.profitability.view',
           'View Profitability',
           'View profitability analytics based on billing revenue and payroll labor cost.',
           'analytics'
       )
    ON CONFLICT (code) DO NOTHING;