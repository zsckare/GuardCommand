-- GuardCommand - Invoice payments / Accounts Receivable

CREATE TABLE invoice_payments (
                                  id UUID PRIMARY KEY,
                                  company_id UUID NOT NULL REFERENCES companies(id),
                                  invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
                                  payment_date DATE NOT NULL,
                                  amount NUMERIC(14,2) NOT NULL,
                                  method VARCHAR(30) NOT NULL,
                                  reference VARCHAR(150) NULL,
                                  notes TEXT NULL,
                                  created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                                  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                  CONSTRAINT chk_invoice_payments_amount CHECK (amount > 0),
                                  CONSTRAINT chk_invoice_payments_method CHECK (
                                      method IN ('CASH', 'CHECK', 'ACH', 'WIRE', 'CREDIT_CARD', 'OTHER')
                                      )
);

CREATE INDEX idx_invoice_payments_company_invoice
    ON invoice_payments(company_id, invoice_id);

CREATE INDEX idx_invoice_payments_company_date
    ON invoice_payments(company_id, payment_date);

INSERT INTO permissions (id, code, name, description, module)
VALUES
    (gen_random_uuid(), 'billing.payment.view', 'View Payments and A/R', 'Allows viewing invoice payments and Accounts Receivable.', 'billing'),
    (gen_random_uuid(), 'billing.payment.create', 'Record Invoice Payments', 'Allows recording payments against finalized invoices.', 'billing'),
    (gen_random_uuid(), 'billing.payment.delete', 'Delete Invoice Payments', 'Allows removing incorrectly recorded invoice payments.', 'billing')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN ('billing.payment.view', 'billing.payment.create', 'billing.payment.delete')
    ON CONFLICT DO NOTHING;
