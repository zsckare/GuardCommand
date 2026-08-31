ALTER TABLE company_schedule_settings
    ADD COLUMN clock_in_grace_minutes INTEGER NOT NULL DEFAULT 5,
    ADD COLUMN clock_out_grace_minutes INTEGER NOT NULL DEFAULT 15;

ALTER TABLE company_schedule_settings
    ADD CONSTRAINT chk_company_schedule_settings_clock_in_grace
        CHECK (
            clock_in_grace_minutes >= 0
                AND clock_in_grace_minutes <= 120
            );

ALTER TABLE company_schedule_settings
    ADD CONSTRAINT chk_company_schedule_settings_clock_out_grace
        CHECK (
            clock_out_grace_minutes >= 0
                AND clock_out_grace_minutes <= 240
            );