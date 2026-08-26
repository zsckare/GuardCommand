/*
 * Schedule Week publication state.
 *
 * Shifts remain independent records.
 *
 * This table only records whether a particular
 * scheduling week for a Branch has already been
 * published.
 *
 * The Company's configured week start time lives
 * in company_schedule_settings and is not
 * duplicated here.
 */


/*
 * ------------------------------------------------
 * Schedule Week States
 * ------------------------------------------------
 */

CREATE TABLE schedule_week_states (
                                      id UUID PRIMARY KEY,

                                      company_id UUID NOT NULL,
                                      branch_id UUID NOT NULL,

    /*
     * Local calendar date representing the
     * beginning of the scheduling week.
     *
     * Example:
     *
     * weekStartDay = MONDAY
     * weekStartTime = 06:00
     *
     * week_start:
     * 2026-08-24
     *
     * Actual operational beginning:
     * 2026-08-24 06:00 local time.
     */
                                      week_start DATE NOT NULL,

                                      published BOOLEAN
                                                      NOT NULL
                                          DEFAULT FALSE,

                                      published_at TIMESTAMPTZ,

                                      published_by_employee_id UUID,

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

                                      CONSTRAINT fk_schedule_week_states_company
                                          FOREIGN KEY (company_id)
                                              REFERENCES companies(id),

                                      CONSTRAINT fk_schedule_week_states_branch
                                          FOREIGN KEY (branch_id)
                                              REFERENCES branches(id),

                                      CONSTRAINT fk_schedule_week_states_published_by
                                          FOREIGN KEY (
                                                       published_by_employee_id
                                              )
                                              REFERENCES employees(id),

    /*
     * Only one publication state may exist for
     * a Branch/week.
     */
                                      CONSTRAINT uq_schedule_week_states_branch_week
                                          UNIQUE (
                                                  company_id,
                                                  branch_id,
                                                  week_start
                                              ),

    /*
     * Published metadata must remain consistent.
     */
                                      CONSTRAINT chk_schedule_week_states_published
                                          CHECK (
                                              (
                                                  published = FALSE
                                                      AND published_at IS NULL
                                                      AND published_by_employee_id IS NULL
                                                  )
                                                  OR
                                              (
                                                  published = TRUE
                                                      AND published_at IS NOT NULL
                                                      AND published_by_employee_id IS NOT NULL
                                                  )
                                              )
);


/*
 * ------------------------------------------------
 * Schedule Week State indexes
 * ------------------------------------------------
 */


/*
 * Company calendar lookup.
 */
CREATE INDEX idx_schedule_week_states_company_week
    ON schedule_week_states (
                             company_id,
                             week_start
        );


/*
 * Fast check:
 *
 * Is this Branch/week already published?
 */
CREATE INDEX idx_schedule_week_states_published
    ON schedule_week_states (
                             branch_id,
                             week_start
        )
    WHERE published = TRUE;