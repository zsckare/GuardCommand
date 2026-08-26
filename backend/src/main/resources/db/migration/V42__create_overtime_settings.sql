CREATE TABLE overtime_settings (
                                   id UUID PRIMARY KEY,

                                   company_id UUID NOT NULL,
                                   state_id UUID NOT NULL,

                                   daily_ot_active BOOLEAN NOT NULL DEFAULT FALSE,
                                   daily_ot_min_hours NUMERIC(6,2) NOT NULL DEFAULT 8,
                                   daily_ot_multiplier NUMERIC(6,3) NOT NULL DEFAULT 1.5,

                                   daily_double_ot_active BOOLEAN NOT NULL DEFAULT FALSE,
                                   daily_double_ot_min_hours NUMERIC(6,2) NOT NULL DEFAULT 12,
                                   daily_double_ot_multiplier NUMERIC(6,3) NOT NULL DEFAULT 2.0,

                                   weekly_ot_active BOOLEAN NOT NULL DEFAULT FALSE,
                                   weekly_ot_min_hours NUMERIC(6,2) NOT NULL DEFAULT 40,
                                   weekly_ot_multiplier NUMERIC(6,3) NOT NULL DEFAULT 1.5,

                                   weekly_double_ot_active BOOLEAN NOT NULL DEFAULT FALSE,
                                   weekly_double_ot_min_hours NUMERIC(6,2) NOT NULL DEFAULT 60,
                                   weekly_double_ot_multiplier NUMERIC(6,3) NOT NULL DEFAULT 2.0,

                                   seventh_day_ot_active BOOLEAN NOT NULL DEFAULT FALSE,
                                   seventh_day_ot_min_hours NUMERIC(6,2) NOT NULL DEFAULT 0,
                                   seventh_day_ot_multiplier NUMERIC(6,3) NOT NULL DEFAULT 1.5,

                                   seventh_day_double_ot_active BOOLEAN NOT NULL DEFAULT FALSE,
                                   seventh_day_double_ot_min_hours NUMERIC(6,2) NOT NULL DEFAULT 8,
                                   seventh_day_double_ot_multiplier NUMERIC(6,3) NOT NULL DEFAULT 2.0,

                                   allow_pyramid_ot BOOLEAN NOT NULL DEFAULT FALSE,

                                   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                   CONSTRAINT fk_overtime_settings_company
                                       FOREIGN KEY (company_id)
                                           REFERENCES companies(id),

                                   CONSTRAINT fk_overtime_settings_state
                                       FOREIGN KEY (state_id)
                                           REFERENCES us_states(id),

                                   CONSTRAINT uq_overtime_settings_company_state
                                       UNIQUE (company_id, state_id),

                                   CONSTRAINT chk_daily_ot_min_hours
                                       CHECK (daily_ot_min_hours >= 0),

                                   CONSTRAINT chk_daily_ot_multiplier
                                       CHECK (daily_ot_multiplier > 0),

                                   CONSTRAINT chk_daily_double_ot_min_hours
                                       CHECK (daily_double_ot_min_hours >= 0),

                                   CONSTRAINT chk_daily_double_ot_multiplier
                                       CHECK (daily_double_ot_multiplier > 0),

                                   CONSTRAINT chk_weekly_ot_min_hours
                                       CHECK (weekly_ot_min_hours >= 0),

                                   CONSTRAINT chk_weekly_ot_multiplier
                                       CHECK (weekly_ot_multiplier > 0),

                                   CONSTRAINT chk_weekly_double_ot_min_hours
                                       CHECK (weekly_double_ot_min_hours >= 0),

                                   CONSTRAINT chk_weekly_double_ot_multiplier
                                       CHECK (weekly_double_ot_multiplier > 0),

                                   CONSTRAINT chk_seventh_day_ot_min_hours
                                       CHECK (seventh_day_ot_min_hours = 0),

                                   CONSTRAINT chk_seventh_day_ot_multiplier
                                       CHECK (seventh_day_ot_multiplier > 0),

                                   CONSTRAINT chk_seventh_day_double_ot_min_hours
                                       CHECK (seventh_day_double_ot_min_hours = 8),

                                   CONSTRAINT chk_seventh_day_double_ot_multiplier
                                       CHECK (seventh_day_double_ot_multiplier > 0),

                                   CONSTRAINT chk_daily_double_requires_daily_ot
                                       CHECK (
                                           NOT daily_double_ot_active
                                               OR daily_ot_active
                                           ),

                                   CONSTRAINT chk_weekly_double_requires_weekly_ot
                                       CHECK (
                                           NOT weekly_double_ot_active
                                               OR weekly_ot_active
                                           ),

                                   CONSTRAINT chk_seventh_day_double_requires_seventh_day_ot
                                       CHECK (
                                           NOT seventh_day_double_ot_active
                                               OR seventh_day_ot_active
                                           )
);

CREATE INDEX idx_overtime_settings_company
    ON overtime_settings(company_id);

CREATE INDEX idx_overtime_settings_state
    ON overtime_settings(state_id);