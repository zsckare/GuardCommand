-- GuardCommand - Credit Memos / finalized-invoice adjustments

CREATE TABLE credit_memo_number_sequences (
                                              company_id UUID NOT NULL REFERENCES companies(id),
                                              credit_year INTEGER NOT NULL,
                                              next_number BIGINT NOT NULL DEFAULT 1,
                                              PRIMARY KEY (company_id, credit_year),
                                              CONSTRAINT chk_credit_memo_sequence_year CHECK (credit_year >= 2000),
                                              CONSTRAINT chk_credit_memo_sequence_next CHECK (next_number > 0)
);

CREATE TABLE credit_memos (
                              id UUID PRIMARY KEY,
                              company_id UUID NOT NULL REFERENCES companies(id),
                              invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
                              credit_number VARCHAR(60) NULL,
                              status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
                              credit_date DATE NOT NULL,
                              reason VARCHAR(500) NOT NULL,
                              subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
                              sales_tax_total NUMERIC(14,2) NOT NULL DEFAULT 0,
                              total NUMERIC(14,2) NOT NULL DEFAULT 0,
                              created_by_employee_id UUID NOT NULL REFERENCES employees(id),
                              finalized_by_employee_id UUID NULL REFERENCES employees(id),
                              finalized_at TIMESTAMPTZ NULL,
                              voided_at TIMESTAMPTZ NULL,
                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                              CONSTRAINT chk_credit_memos_status CHECK (status IN ('DRAFT', 'FINALIZED', 'VOID')),
                              CONSTRAINT chk_credit_memos_amounts CHECK (subtotal >= 0 AND sales_tax_total >= 0 AND total >= 0)
);

CREATE UNIQUE INDEX uq_credit_memos_company_number
    ON credit_memos(company_id, credit_number)
    WHERE credit_number IS NOT NULL;

CREATE INDEX idx_credit_memos_company_invoice
    ON credit_memos(company_id, invoice_id);

CREATE TABLE credit_memo_lines (
                                   id UUID PRIMARY KEY,
                                   credit_memo_id UUID NOT NULL REFERENCES credit_memos(id) ON DELETE CASCADE,
                                   description VARCHAR(500) NOT NULL,
                                   quantity NUMERIC(10,4) NOT NULL,
                                   unit_price NUMERIC(14,4) NOT NULL,
                                   amount NUMERIC(14,2) NOT NULL,
                                   sales_tax_rate NUMERIC(7,4) NOT NULL DEFAULT 0,
                                   sales_tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
                                   total NUMERIC(14,2) NOT NULL DEFAULT 0,
                                   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                   CONSTRAINT chk_credit_memo_lines_values CHECK (
                                       quantity > 0 AND unit_price >= 0 AND amount >= 0
                                           AND sales_tax_rate >= 0 AND sales_tax_rate <= 100
                                           AND sales_tax_amount >= 0 AND total >= 0
                                       )
);

INSERT INTO permissions (id, code, name, description, module)
VALUES
    (gen_random_uuid(), 'billing.credit.view', 'View Credit Memos', 'Allows viewing credit memos and finalized invoice adjustments.', 'billing'),
    (gen_random_uuid(), 'billing.credit.create', 'Create Credit Memos', 'Allows creating Draft credit memos against finalized invoices.', 'billing'),
    (gen_random_uuid(), 'billing.credit.update', 'Update Credit Memos', 'Allows editing Draft credit memos.', 'billing'),
    (gen_random_uuid(), 'billing.credit.finalize', 'Finalize Credit Memos', 'Allows finalizing credit memos and assigning a credit number.', 'billing'),
    (gen_random_uuid(), 'billing.credit.void', 'Void Credit Memos', 'Allows voiding Draft or Finalized credit memos.', 'billing')
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
         CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN (
                 'billing.credit.view',
                 'billing.credit.create',
                 'billing.credit.update',
                 'billing.credit.finalize',
                 'billing.credit.void'
    )
    ON CONFLICT DO NOTHING;
