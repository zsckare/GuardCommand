-- GuardCommand - Allow DRAFT Invoice VOID to release Billing periods
--
-- V86 intentionally made processed Shift Hours periods immutable. Billing later
-- introduced a valid lifecycle exception: when a DRAFT Invoice is voided, only
-- the exact Billing periods consumed by that Draft must become invoiceable again.
--
-- This migration keeps the original protection and allows TRUE -> FALSE only
-- when all of the following are true:
--   1. InvoiceAdminRepository marked the current transaction with the Invoice ID.
--   2. That Invoice still exists and is DRAFT.
--   3. The period being released is linked to that exact Invoice through
--      invoice_shift_periods -> invoice_shifts -> invoice_locations.
--   4. No business data on the period is changed; only is_processed and
--      updated_at may change.
--
-- FINALIZED invoices never use this exception. Their periods remain processed
-- when the Invoice is voided.

CREATE OR REPLACE FUNCTION protect_processed_shift_hours_period()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
v_invoice_setting TEXT;
    v_invoice_id UUID;
    v_authorized BOOLEAN := FALSE;
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.is_processed THEN
            RAISE EXCEPTION
                'Processed shift hours period % cannot be deleted',
                OLD.id;
END IF;

RETURN OLD;
END IF;

    -- Unprocessed periods keep the original V86 behavior. This includes the
    -- normal FALSE -> TRUE transition used by Billing/Payroll consumption.
    IF NOT OLD.is_processed THEN
        RETURN NEW;
END IF;

    -- A processed row normally remains completely immutable. The only allowed
    -- exception is TRUE -> FALSE while voiding the exact DRAFT Invoice that
    -- consumed the period.
    IF OLD.is_processed AND NOT NEW.is_processed THEN
        v_invoice_setting :=
            current_setting(
                'guardcommand.billing_void_invoice_id',
                TRUE
            );

        IF v_invoice_setting IS NOT NULL
           AND btrim(v_invoice_setting) <> '' THEN
BEGIN
                v_invoice_id := v_invoice_setting::UUID;
EXCEPTION
                WHEN invalid_text_representation THEN
                    v_invoice_id := NULL;
END;
END IF;

        IF v_invoice_id IS NOT NULL THEN
SELECT EXISTS (
    SELECT 1
    FROM invoice_shift_periods isp
             INNER JOIN invoice_shifts ish
                        ON ish.id = isp.invoice_shift_id
             INNER JOIN invoice_locations il
                        ON il.id = ish.invoice_location_id
             INNER JOIN invoices i
                        ON i.id = il.invoice_id
    WHERE isp.shift_hours_calculation_period_id = OLD.id
      AND i.id = v_invoice_id
      AND i.status = 'DRAFT'
)
INTO v_authorized;
END IF;

        IF v_authorized
           AND (
               to_jsonb(NEW) - 'is_processed' - 'updated_at'
           ) = (
               to_jsonb(OLD) - 'is_processed' - 'updated_at'
           ) THEN
            RETURN NEW;
END IF;
END IF;

    RAISE EXCEPTION
        'Processed shift hours period % cannot be modified',
        OLD.id;
END;
$$;
