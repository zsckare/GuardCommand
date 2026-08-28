-- Adds actual employee break clock timestamps.
--
-- Scheduled break times remain in start_local_datetime/end_local_datetime.
-- These new UTC timestamps represent what actually happened during the shift.
ALTER TABLE shift_breaks
    ADD COLUMN employee_clock_in_utc TIMESTAMPTZ NULL,
    ADD COLUMN employee_clock_out_utc TIMESTAMPTZ NULL;

ALTER TABLE shift_breaks
    ADD CONSTRAINT chk_shift_break_clock_order
        CHECK (
            employee_clock_out_utc IS NULL
                OR (
                employee_clock_in_utc IS NOT NULL
                    AND employee_clock_out_utc >= employee_clock_in_utc
                )
            );
