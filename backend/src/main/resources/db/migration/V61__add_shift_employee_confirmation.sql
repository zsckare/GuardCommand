/*
 * Employee Shift confirmation.
 *
 * A confirmation belongs to one exact Shift version. If an administrator
 * edits the Shift later, Shift.version increments and the old confirmation
 * automatically becomes stale.
 */
ALTER TABLE shifts
    ADD COLUMN employee_confirmed_at TIMESTAMPTZ NULL,
    ADD COLUMN employee_confirmed_version BIGINT NULL;

ALTER TABLE shifts
    ADD CONSTRAINT chk_shifts_employee_confirmation
        CHECK (
            (
                employee_confirmed_at IS NULL
                    AND employee_confirmed_version IS NULL
                )
                OR
            (
                employee_confirmed_at IS NOT NULL
                    AND employee_confirmed_version IS NOT NULL
                    AND employee_confirmed_version >= 0
                )
            );
