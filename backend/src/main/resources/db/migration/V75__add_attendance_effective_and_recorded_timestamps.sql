ALTER TABLE attendance_events
    RENAME COLUMN occurred_at TO effective_at;

ALTER TABLE attendance_events
    ADD COLUMN recorded_at TIMESTAMPTZ;

/*
 * Existing Clock In / Clock Out events were recorded at the same moment they
 * became effective, so their historical recorded_at value is the old
 * effective timestamp.
 */
UPDATE attendance_events
SET recorded_at = effective_at
WHERE recorded_at IS NULL;

ALTER TABLE attendance_events
    ALTER COLUMN recorded_at SET NOT NULL;

/*
 * Confirm Shift is an administrative Schedule action that applies the
 * scheduled Shift times retroactively while preserving the real audit time.
 */
ALTER TABLE attendance_events
DROP CONSTRAINT chk_attendance_events_source;

ALTER TABLE attendance_events
    ADD CONSTRAINT chk_attendance_events_source
        CHECK (
            source IN (
                       'MOBILE_APP',
                       'WEB_SCHEDULE',
                       'WEB_SCHEDULE_CONFIRMATION',
                       'WEB_LIVE_OPERATIONS',
                       'ADMIN_API'
                )
            );
