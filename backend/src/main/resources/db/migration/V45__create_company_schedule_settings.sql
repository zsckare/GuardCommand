CREATE TABLE company_schedule_settings (
                                           id UUID PRIMARY KEY,

                                           company_id UUID NOT NULL,

                                           week_start_day VARCHAR(20) NOT NULL DEFAULT 'MONDAY',
                                           week_start_time TIME NOT NULL DEFAULT '00:00:00',

                                           payroll_split_day BOOLEAN NOT NULL DEFAULT FALSE,
                                           billing_split_day BOOLEAN NOT NULL DEFAULT FALSE,

                                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                           updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                           CONSTRAINT fk_company_schedule_settings_company
                                               FOREIGN KEY (company_id)
                                                   REFERENCES companies(id),

                                           CONSTRAINT uq_company_schedule_settings_company
                                               UNIQUE (company_id),

                                           CONSTRAINT chk_company_schedule_settings_week_start_day
                                               CHECK (
                                                   week_start_day IN (
                                                                      'MONDAY',
                                                                      'TUESDAY',
                                                                      'WEDNESDAY',
                                                                      'THURSDAY',
                                                                      'FRIDAY',
                                                                      'SATURDAY',
                                                                      'SUNDAY'
                                                       )
                                                   )
);