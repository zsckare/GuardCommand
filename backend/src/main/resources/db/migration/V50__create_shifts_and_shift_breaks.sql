/*
 * Schedule core tables.
 *
 * Shifts are independent records and are not
 * owned by a weekly SchedulePeriod.
 *
 * Scheduled times are stored as local timestamps
 * because they represent the operational time
 * configured for the Location.
 *
 * Actual, Payroll, and Billing clocks are stored
 * as TIMESTAMPTZ because they represent real
 * instants in time.
 */


/*
 * ------------------------------------------------
 * Shifts
 * ------------------------------------------------
 */

CREATE TABLE shifts (
                        id UUID PRIMARY KEY,

                        company_id UUID NOT NULL,
                        branch_id UUID NOT NULL,
                        client_id UUID NOT NULL,
                        location_id UUID NOT NULL,

    /*
     * A Shift may belong directly to a Location
     * without belonging to a Site.
     */
                        site_id UUID,

    /*
     * NULL means this is an Open Shift.
     */
                        employee_id UUID,

    /*
     * Scheduled local date/time.
     *
     * The timezone is resolved through Location.
     */
                        start_local_datetime TIMESTAMP NOT NULL,
                        end_local_datetime TIMESTAMP NOT NULL,

    /*
     * Employee actual clocks.
     */
                        employee_clockin_utc TIMESTAMPTZ,
                        employee_clockout_utc TIMESTAMPTZ,

    /*
     * Payroll clocks.
     */
                        payroll_clockin_utc TIMESTAMPTZ,
                        payroll_clockout_utc TIMESTAMPTZ,

    /*
     * Billing clocks.
     */
                        billing_clockin_utc TIMESTAMPTZ,
                        billing_clockout_utc TIMESTAMPTZ,

    /*
     * Publication:
     *
     * DRAFT
     * PUBLISHED
     */
                        publication_status VARCHAR(20)
                            NOT NULL
                            DEFAULT 'DRAFT',

    /*
     * Lifecycle:
     *
     * ACTIVE
     * CANCELLED
     */
                        lifecycle_status VARCHAR(20)
                            NOT NULL
                            DEFAULT 'ACTIVE',

                        notes TEXT,

    /*
     * Optimistic concurrency version.
     */
                        version BIGINT
                            NOT NULL
                            DEFAULT 0,

                        created_by_employee_id UUID NOT NULL,
                        updated_by_employee_id UUID NOT NULL,

                        published_by_employee_id UUID,

                        published_at TIMESTAMPTZ,
                        cancelled_at TIMESTAMPTZ,

                        created_at TIMESTAMPTZ
                            NOT NULL
                            DEFAULT NOW(),

                        updated_at TIMESTAMPTZ
                            NOT NULL
                            DEFAULT NOW(),

    /*
     * ------------------------------------------------
     * Foreign Keys
     * ------------------------------------------------
     */

                        CONSTRAINT fk_shifts_company
                            FOREIGN KEY (company_id)
                                REFERENCES companies(id),

                        CONSTRAINT fk_shifts_branch
                            FOREIGN KEY (branch_id)
                                REFERENCES branches(id),

                        CONSTRAINT fk_shifts_client
                            FOREIGN KEY (client_id)
                                REFERENCES clients(id),

                        CONSTRAINT fk_shifts_location
                            FOREIGN KEY (location_id)
                                REFERENCES locations(id),

                        CONSTRAINT fk_shifts_site
                            FOREIGN KEY (site_id)
                                REFERENCES sites(id),

                        CONSTRAINT fk_shifts_employee
                            FOREIGN KEY (employee_id)
                                REFERENCES employees(id),

                        CONSTRAINT fk_shifts_created_by_employee
                            FOREIGN KEY (created_by_employee_id)
                                REFERENCES employees(id),

                        CONSTRAINT fk_shifts_updated_by_employee
                            FOREIGN KEY (updated_by_employee_id)
                                REFERENCES employees(id),

                        CONSTRAINT fk_shifts_published_by_employee
                            FOREIGN KEY (published_by_employee_id)
                                REFERENCES employees(id),

    /*
     * ------------------------------------------------
     * Constraints
     * ------------------------------------------------
     */

                        CONSTRAINT chk_shifts_datetime
                            CHECK (
                                end_local_datetime >
                                start_local_datetime
                                ),

                        CONSTRAINT chk_shifts_publication_status
                            CHECK (
                                publication_status IN (
                                                       'DRAFT',
                                                       'PUBLISHED'
                                    )
                                ),

                        CONSTRAINT chk_shifts_lifecycle_status
                            CHECK (
                                lifecycle_status IN (
                                                     'ACTIVE',
                                                     'CANCELLED'
                                    )
                                ),

                        CONSTRAINT chk_shifts_version
                            CHECK (
                                version >= 0
                                ),

    /*
     * If publishedAt exists, the Shift should
     * already be in PUBLISHED state.
     */
                        CONSTRAINT chk_shifts_published_state
                            CHECK (
                                published_at IS NULL
                                    OR publication_status = 'PUBLISHED'
                                ),

    /*
     * A cancelled Shift must have cancelledAt.
     *
     * An active Shift must not have cancelledAt.
     */
                        CONSTRAINT chk_shifts_cancelled_state
                            CHECK (
                                (
                                    lifecycle_status = 'ACTIVE'
                                        AND cancelled_at IS NULL
                                    )
                                    OR
                                (
                                    lifecycle_status = 'CANCELLED'
                                        AND cancelled_at IS NOT NULL
                                    )
                                )
);


/*
 * ------------------------------------------------
 * Shift indexes
 * ------------------------------------------------
 */


/*
 * General Company range query.
 *
 * Used by Month / Week / Day views.
 */
CREATE INDEX idx_shifts_company_datetime
    ON shifts (
               company_id,
               start_local_datetime,
               end_local_datetime
        );


/*
 * Primary Branch Schedule query.
 */
CREATE INDEX idx_shifts_branch_datetime
    ON shifts (
               branch_id,
               start_local_datetime,
               end_local_datetime
        );


/*
 * Employee Schedule / overlap queries.
 */
CREATE INDEX idx_shifts_employee_datetime
    ON shifts (
               employee_id,
               start_local_datetime,
               end_local_datetime
        )
    WHERE employee_id IS NOT NULL;


/*
 * Client filtering.
 */
CREATE INDEX idx_shifts_client_datetime
    ON shifts (
               client_id,
               start_local_datetime
        );


/*
 * Location filtering.
 */
CREATE INDEX idx_shifts_location_datetime
    ON shifts (
               location_id,
               start_local_datetime
        );


/*
 * Site filtering.
 *
 * site_id may be NULL.
 */
CREATE INDEX idx_shifts_site_datetime
    ON shifts (
               site_id,
               start_local_datetime
        )
    WHERE site_id IS NOT NULL;


/*
 * Open Shift lookup.
 */
CREATE INDEX idx_shifts_open
    ON shifts (
               branch_id,
               start_local_datetime
        )
    WHERE employee_id IS NULL
      AND lifecycle_status = 'ACTIVE';


/*
 * Draft Shift lookup used by publishing.
 */
CREATE INDEX idx_shifts_draft
    ON shifts (
               branch_id,
               start_local_datetime
        )
    WHERE publication_status = 'DRAFT'
      AND lifecycle_status = 'ACTIVE';


/*
 * Published Shift lookup.
 */
CREATE INDEX idx_shifts_published
    ON shifts (
               branch_id,
               start_local_datetime
        )
    WHERE publication_status = 'PUBLISHED'
      AND lifecycle_status = 'ACTIVE';


/*
 * ------------------------------------------------
 * Shift Breaks
 * ------------------------------------------------
 *
 * A Shift may have zero or many breaks.
 *
 * Break behavior for Payroll and Billing is
 * defined by break_types.
 * ------------------------------------------------
 */

CREATE TABLE shift_breaks (
                              id UUID PRIMARY KEY,

                              shift_id UUID NOT NULL,
                              break_type_id UUID NOT NULL,

    /*
     * A break may have a scheduled local
     * start/end time.
     *
     * Both may also be NULL when only a duration
     * is configured.
     */
                              start_local_datetime TIMESTAMP,
                              end_local_datetime TIMESTAMP,

                              duration_minutes INTEGER NOT NULL,

                              created_at TIMESTAMPTZ
                                  NOT NULL
                                  DEFAULT NOW(),

                              updated_at TIMESTAMPTZ
                                  NOT NULL
                                  DEFAULT NOW(),

    /*
     * ------------------------------------------------
     * Foreign Keys
     * ------------------------------------------------
     */

                              CONSTRAINT fk_shift_breaks_shift
                                  FOREIGN KEY (shift_id)
                                      REFERENCES shifts(id),

                              CONSTRAINT fk_shift_breaks_break_type
                                  FOREIGN KEY (break_type_id)
                                      REFERENCES break_types(id),

    /*
     * ------------------------------------------------
     * Constraints
     * ------------------------------------------------
     */

                              CONSTRAINT chk_shift_breaks_duration
                                  CHECK (
                                      duration_minutes > 0
                                      ),

    /*
     * Both scheduled values must either exist
     * together or both be NULL.
     */
                              CONSTRAINT chk_shift_breaks_datetime_pair
                                  CHECK (
                                      (
                                          start_local_datetime IS NULL
                                              AND end_local_datetime IS NULL
                                          )
                                          OR
                                      (
                                          start_local_datetime IS NOT NULL
                                              AND end_local_datetime IS NOT NULL
                                          )
                                      ),

                              CONSTRAINT chk_shift_breaks_datetime
                                  CHECK (
                                      start_local_datetime IS NULL
                                          OR end_local_datetime >
                                             start_local_datetime
                                      )
);


/*
 * ------------------------------------------------
 * Shift Break indexes
 * ------------------------------------------------
 */

CREATE INDEX idx_shift_breaks_shift
    ON shift_breaks (
                     shift_id
        );

CREATE INDEX idx_shift_breaks_break_type
    ON shift_breaks (
                     break_type_id
        );