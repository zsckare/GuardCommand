-- GuardCommand - Expand notification type constraint for Self-Service workflows.
--
-- V91 created chk_notifications_type_code before Open Shift and Shift Swap
-- notifications existed. The application enum now contains additional types,
-- so PostgreSQL must allow every NotificationType currently produced by the app.
--
-- This is intentionally additive. Do not edit V91 because it may already be
-- applied in existing environments.

ALTER TABLE notifications
DROP CONSTRAINT IF EXISTS chk_notifications_type_code;

ALTER TABLE notifications
    ADD CONSTRAINT chk_notifications_type_code
        CHECK (
            type_code IN (
                          'TIME_OFF_APPROVED',
                          'TIME_OFF_DENIED',
                          'TIME_OFF_CANCELLED',
                          'SHIFT_ASSIGNED',
                          'SHIFT_UPDATED',
                          'SHIFT_CANCELLED',
                          'COVERAGE_ASSIGNED',
                          'COVERAGE_UPDATED',

                          'OPEN_SHIFT_REQUESTED',
                          'OPEN_SHIFT_APPROVED',
                          'OPEN_SHIFT_REJECTED',

                          'SHIFT_SWAP_PROPOSED',
                          'SHIFT_SWAP_REVIEW_REQUIRED',
                          'SHIFT_SWAP_ACCEPTED',
                          'SHIFT_SWAP_APPROVED',
                          'SHIFT_SWAP_REJECTED',
                          'SHIFT_SWAP_CANCELLED'
                )
            );
