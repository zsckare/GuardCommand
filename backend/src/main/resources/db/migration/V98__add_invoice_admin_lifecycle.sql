-- GuardCommand - Billing Admin / Invoice lifecycle support
--
-- Adds invoice-number sequencing and Billing permissions.
-- Invoice numbers are allocated only when a DRAFT is finalized.

CREATE TABLE invoice_number_sequences (
    company_id UUID NOT NULL REFERENCES companies(id),
    invoice_year INTEGER NOT NULL,
    next_number BIGINT NOT NULL DEFAULT 1,

    CONSTRAINT pk_invoice_number_sequences
        PRIMARY KEY (company_id, invoice_year),

    CONSTRAINT chk_invoice_number_sequences_year
        CHECK (invoice_year >= 2000),

    CONSTRAINT chk_invoice_number_sequences_next
        CHECK (next_number > 0)
);

INSERT INTO permissions (id, code, name, description, module)
VALUES
    (gen_random_uuid(), 'billing.invoice.view', 'View Invoices', 'Allows viewing invoice lists, invoice details and invoice PDFs.', 'billing'),
    (gen_random_uuid(), 'billing.invoice.generate', 'Generate Invoices', 'Allows generating Draft invoices from unprocessed Billing hours.', 'billing'),
    (gen_random_uuid(), 'billing.invoice.update', 'Update Draft Invoices', 'Allows editing Draft invoice metadata and removing generated Additional Item lines.', 'billing'),
    (gen_random_uuid(), 'billing.invoice.finalize', 'Finalize Invoices', 'Allows assigning invoice numbers and finalizing Draft invoices.', 'billing'),
    (gen_random_uuid(), 'billing.invoice.void', 'Void Invoices', 'Allows voiding Draft or Finalized invoices.', 'billing')
ON CONFLICT DO NOTHING;

-- Billing administration is initially restricted to tenant administrators.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name IN ('TENANT_ADMINISTRATOR', 'Administrator')
  AND p.code IN (
      'billing.invoice.view',
      'billing.invoice.generate',
      'billing.invoice.update',
      'billing.invoice.finalize',
      'billing.invoice.void'
  )
ON CONFLICT DO NOTHING;
