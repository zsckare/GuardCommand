/*
 * Shift lifecycle now distinguishes scheduling from attendance execution:
 *
 * ACTIVE       -> scheduled and not clocked in
 * IN_PROGRESS  -> employee has clocked in
 * COMPLETED    -> employee has clocked out
 * CANCELLED    -> administratively cancelled
 */

ALTER TABLE shifts
DROP CONSTRAINT chk_shifts_lifecycle_status;

ALTER TABLE shifts
    ADD CONSTRAINT chk_shifts_lifecycle_status
        CHECK (
            lifecycle_status IN (
                                 'ACTIVE',
                                 'IN_PROGRESS',
                                 'COMPLETED',
                                 'CANCELLED'
                )
            );

ALTER TABLE shifts
DROP CONSTRAINT chk_shifts_cancelled_state;

ALTER TABLE shifts
    ADD CONSTRAINT chk_shifts_cancelled_state
        CHECK (
            (
                lifecycle_status = 'CANCELLED'
                    AND cancelled_at IS NOT NULL
                )
                OR
            (
                lifecycle_status <> 'CANCELLED'
                    AND cancelled_at IS NULL
                )
            );
