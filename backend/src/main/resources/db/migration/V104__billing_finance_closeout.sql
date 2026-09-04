-- GuardCommand - Billing finance closeout
-- Preserve invoice-run failure reason for operational troubleshooting.

ALTER TABLE invoice_runs
    ADD COLUMN failure_message VARCHAR(1000) NULL;
