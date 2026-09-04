-- GuardCommand - Company Billing Settings and seller invoice snapshots

CREATE TABLE company_billing_settings (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL UNIQUE REFERENCES companies(id) ON DELETE CASCADE,

                                          legal_name VARCHAR(255) NULL,
                                          address_line_1 VARCHAR(300) NULL,
                                          address_line_2 VARCHAR(300) NULL,
                                          city VARCHAR(150) NULL,
                                          state VARCHAR(150) NULL,
                                          postal_code VARCHAR(30) NULL,
                                          country VARCHAR(100) NULL,
                                          phone VARCHAR(50) NULL,
                                          billing_email VARCHAR(320) NULL,
                                          logo_url VARCHAR(1000) NULL,

                                          invoice_prefix VARCHAR(20) NOT NULL DEFAULT 'INV',
                                          default_due_days INTEGER NOT NULL DEFAULT 30,
                                          invoice_footer TEXT NULL,
                                          payment_instructions TEXT NULL,

                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                          CONSTRAINT chk_company_billing_settings_due_days
                                              CHECK (default_due_days >= 0 AND default_due_days <= 365)
);

INSERT INTO company_billing_settings (
    id,
    company_id,
    legal_name,
    invoice_prefix,
    default_due_days
)
SELECT
    gen_random_uuid(),
    c.id,
    c.name,
    'INV',
    30
FROM companies c
    ON CONFLICT (company_id) DO NOTHING;

-- Seller information is snapshotted on every invoice so a historical PDF does
-- not change when Company Billing Settings are edited later.
ALTER TABLE invoices
    ADD COLUMN seller_name VARCHAR(255) NULL,
    ADD COLUMN seller_address_line_1 VARCHAR(300) NULL,
    ADD COLUMN seller_address_line_2 VARCHAR(300) NULL,
    ADD COLUMN seller_city VARCHAR(150) NULL,
    ADD COLUMN seller_state VARCHAR(150) NULL,
    ADD COLUMN seller_postal_code VARCHAR(30) NULL,
    ADD COLUMN seller_country VARCHAR(100) NULL,
    ADD COLUMN seller_phone VARCHAR(50) NULL,
    ADD COLUMN seller_billing_email VARCHAR(320) NULL,
    ADD COLUMN seller_logo_url VARCHAR(1000) NULL,
    ADD COLUMN invoice_footer TEXT NULL,
    ADD COLUMN payment_instructions TEXT NULL;

UPDATE invoices i
SET seller_name = c.name
    FROM companies c
WHERE c.id = i.company_id
  AND i.seller_name IS NULL;

INSERT INTO permissions (id, code, name, description, module)
VALUES
    (gen_random_uuid(), 'billing.settings.view', 'View Billing Settings', 'Allows viewing Company Billing Settings.', 'billing'),
    (gen_random_uuid(), 'billing.settings.update', 'Update Billing Settings', 'Allows updating Company Billing Settings.', 'billing')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('billing.settings.view', 'billing.settings.update')
    ON CONFLICT DO NOTHING;
