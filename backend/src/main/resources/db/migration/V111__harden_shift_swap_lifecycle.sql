-- GuardCommand - harden Shift Swap lifecycle concurrency.
--
-- Only one active swap workflow may exist for a Shift at a time. Historical
-- APPROVED / REJECTED / CANCELLED / EXPIRED rows remain untouched.
CREATE UNIQUE INDEX IF NOT EXISTS uq_shift_swap_active_per_shift
    ON shift_swap_requests(company_id, shift_id)
    WHERE status IN ('REQUESTED', 'ACCEPTED');
