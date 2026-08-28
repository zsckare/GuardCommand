/*
 * Recurring Schedule Shift Series.
 *
 * A Shift Series stores the recurrence definition.
 * Generated shifts remain normal Shift records and
 * reference the series through shifts.shift_series_id.
 */

CREATE TABLE shift_series (
                              id UUID PRIMARY KEY,

                              company_id UUID NOT NULL,
                              branch_id UUID NOT NULL,
                              client_id UUID NOT NULL,
                              location_id UUID NOT NULL,
                              site_id UUID,
                              employee_id UUID,

                              start_date DATE NOT NULL,
                              end_date DATE NOT NULL,

                              start_time TIME NOT NULL,
                              end_time TIME NOT NULL,

    /*
     * Comma-separated java.time.DayOfWeek names.
     * Example: MONDAY,WEDNESDAY,FRIDAY
     */
                              days_of_week VARCHAR(100) NOT NULL,

                              billable_ot BOOLEAN NOT NULL DEFAULT FALSE,
                              billable_only BOOLEAN NOT NULL DEFAULT FALSE,

                              notes TEXT,

                              status VARCHAR(20)
                                  NOT NULL
                                  DEFAULT 'ACTIVE',

                              created_by_employee_id UUID NOT NULL,
                              updated_by_employee_id UUID NOT NULL,

                              created_at TIMESTAMPTZ
                                  NOT NULL
                                  DEFAULT NOW(),

                              updated_at TIMESTAMPTZ
                                  NOT NULL
                                  DEFAULT NOW(),

                              CONSTRAINT fk_shift_series_company
                                  FOREIGN KEY (company_id)
                                      REFERENCES companies(id),

                              CONSTRAINT fk_shift_series_branch
                                  FOREIGN KEY (branch_id)
                                      REFERENCES branches(id),

                              CONSTRAINT fk_shift_series_client
                                  FOREIGN KEY (client_id)
                                      REFERENCES clients(id),

                              CONSTRAINT fk_shift_series_location
                                  FOREIGN KEY (location_id)
                                      REFERENCES locations(id),

                              CONSTRAINT fk_shift_series_site
                                  FOREIGN KEY (site_id)
                                      REFERENCES sites(id),

                              CONSTRAINT fk_shift_series_employee
                                  FOREIGN KEY (employee_id)
                                      REFERENCES employees(id),

                              CONSTRAINT fk_shift_series_created_by_employee
                                  FOREIGN KEY (created_by_employee_id)
                                      REFERENCES employees(id),

                              CONSTRAINT fk_shift_series_updated_by_employee
                                  FOREIGN KEY (updated_by_employee_id)
                                      REFERENCES employees(id),

                              CONSTRAINT chk_shift_series_date_range
                                  CHECK (end_date >= start_date),

                              CONSTRAINT chk_shift_series_days
                                  CHECK (length(trim(days_of_week)) > 0),

                              CONSTRAINT chk_shift_series_status
                                  CHECK (
                                      status IN (
                                                 'ACTIVE',
                                                 'ENDED',
                                                 'CANCELLED'
                                          )
                                      )
);

CREATE INDEX idx_shift_series_company_branch
    ON shift_series(
                    company_id,
                    branch_id
        );

CREATE INDEX idx_shift_series_date_range
    ON shift_series(
                    start_date,
                    end_date
        );

ALTER TABLE shifts
    ADD COLUMN shift_series_id UUID;

ALTER TABLE shifts
    ADD CONSTRAINT fk_shifts_shift_series
        FOREIGN KEY (shift_series_id)
            REFERENCES shift_series(id);

CREATE INDEX idx_shifts_shift_series
    ON shifts(shift_series_id);
