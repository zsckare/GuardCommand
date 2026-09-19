-- GuardCommand - Accounts Receivable collection activity

CREATE TABLE ar_collection_activities (
                                          id UUID PRIMARY KEY,
                                          company_id UUID NOT NULL REFERENCES companies(id),
                                          invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
                                          activity_type VARCHAR(30) NOT NULL,
                                          note TEXT NOT NULL,
                                          promised_payment_date DATE NULL,
                                          next_follow_up_date DATE NULL,
                                          created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          CONSTRAINT chk_ar_collection_activity_type CHECK (
                                              activity_type IN ('NOTE', 'EMAIL', 'PHONE_CALL', 'PAYMENT_PROMISE', 'DISPUTE', 'OTHER')
                                              )
);

CREATE INDEX idx_ar_collection_company_invoice
    ON ar_collection_activities(company_id, invoice_id, created_at DESC);

CREATE INDEX idx_ar_collection_follow_up
    ON ar_collection_activities(company_id, next_follow_up_date)
    WHERE next_follow_up_date IS NOT NULL;

INSERT INTO permissions (id, code, name, description, module)
VALUES
    (gen_random_uuid(), 'billing.collections.view', 'View Collection Activity', 'Allows viewing Accounts Receivable collection activity.', 'billing'),
    (gen_random_uuid(), 'billing.collections.manage', 'Manage Collection Activity', 'Allows recording Accounts Receivable collection activity and follow-up dates.', 'billing')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('billing.collections.view', 'billing.collections.manage')
    ON CONFLICT DO NOTHING;
