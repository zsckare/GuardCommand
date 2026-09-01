/*
 * =====================================================================
 * GuardCommand
 * Shift Hours Calculation - Calculation Input Function
 * =====================================================================
 *
 * This function prepares the complete raw dataset required by the
 * backend Shift Hours Calculation module.
 *
 * IMPORTANT:
 *
 * This database function DOES NOT calculate:
 *
 * - Regular hours
 * - Overtime
 * - Double overtime
 * - Seventh-day overtime
 * - Holiday hours
 * - Payroll amounts
 * - Billing amounts
 * - Break deductions
 *
 * All business rules and calculations are intentionally implemented
 * later in Kotlin.
 *
 * The database is only responsible for retrieving the relevant Shift
 * set and the configuration/context required to calculate it.
 *
 * A Shift recalculation may affect multiple Shifts because overtime
 * totals can depend on the Employee's entire operational week.
 *
 * Reassignment is particularly important:
 *
 * - The previous Employee may lose hours.
 * - The current/new Employee may gain hours.
 *
 * Therefore the function can retrieve Shifts for both Employees within
 * the operational week containing the target Shift.
 * =====================================================================
 */


DROP FUNCTION IF EXISTS get_shifts_to_calculate(
    UUID,
    UUID,
    UUID,
    UUID
    );


CREATE OR REPLACE FUNCTION get_shifts_to_calculate(
    p_company_id UUID,
    p_shift_id UUID,
    p_previous_employee_id UUID DEFAULT NULL,
    p_current_employee_id UUID DEFAULT NULL
)
RETURNS TABLE (
    shift_id UUID,
    company_id UUID,
    branch_id UUID,
    client_id UUID,
    location_id UUID,
    employee_id UUID,

    /*
     * Employee payroll context.
     */
    employee_pay_type VARCHAR,
    employee_salary_amount NUMERIC,
    employee_pay_frequency VARCHAR,
    employee_hourly_rate NUMERIC,

    /*
     * Location context.
     */
    location_timezone VARCHAR,
    location_state VARCHAR,

    pay_rate NUMERIC,
    bill_rate NUMERIC,

    /*
     * Contract context.
     */
    contract_id UUID,
    contract_version_id UUID,
    contract_version_number INTEGER,
    contract_version_status VARCHAR,
    contract_effective_date DATE,

    overtime_multiplier NUMERIC,
    double_time_multiplier NUMERIC,

    /*
     * Holidays configured on the historical Contract Version.
     */
    holidays JSONB,

    /*
     * Overtime jurisdiction.
     */
    overtime_state_id UUID,
    overtime_state_code VARCHAR,
    overtime_state_name VARCHAR,

    /*
     * Daily Overtime.
     */
    daily_ot_active BOOLEAN,
    daily_ot_min_hours NUMERIC,
    daily_ot_multiplier NUMERIC,

    /*
     * Daily Double Overtime.
     */
    daily_double_ot_active BOOLEAN,
    daily_double_ot_min_hours NUMERIC,
    daily_double_ot_multiplier NUMERIC,

    /*
     * Weekly Overtime.
     */
    weekly_ot_active BOOLEAN,
    weekly_ot_min_hours NUMERIC,
    weekly_ot_multiplier NUMERIC,

    /*
     * Weekly Double Overtime.
     */
    weekly_double_ot_active BOOLEAN,
    weekly_double_ot_min_hours NUMERIC,
    weekly_double_ot_multiplier NUMERIC,

    /*
     * Seventh Day Overtime.
     */
    seventh_day_ot_active BOOLEAN,
    seventh_day_ot_min_hours NUMERIC,
    seventh_day_ot_multiplier NUMERIC,

    /*
     * Seventh Day Double Overtime.
     */
    seventh_day_double_ot_active BOOLEAN,
    seventh_day_double_ot_min_hours NUMERIC,
    seventh_day_double_ot_multiplier NUMERIC,

    /*
     * Whether overtime categories are allowed to pyramid.
     */
    allow_pyramid_ot BOOLEAN,

    /*
     * Shift times.
     */
    scheduled_start_local TIMESTAMP,
    scheduled_end_local TIMESTAMP,

    employee_clock_in_utc TIMESTAMPTZ,
    employee_clock_out_utc TIMESTAMPTZ,

    payroll_clock_in_utc TIMESTAMPTZ,
    payroll_clock_out_utc TIMESTAMPTZ,

    billing_clock_in_utc TIMESTAMPTZ,
    billing_clock_out_utc TIMESTAMPTZ,

    billable_ot BOOLEAN,
    billable_only BOOLEAN,

    /*
     * Shift Breaks.
     */
    breaks JSONB,

    lifecycle_status VARCHAR,
    publication_status VARCHAR,

    /*
     * Operational week.
     */
    week_start_day VARCHAR,
    week_start_time TIME,

    week_start DATE,
    week_end DATE,

    week_range_start TIMESTAMP,
    week_range_end TIMESTAMP,

    /*
     * Daily splitting configuration.
     *
     * These values are raw settings only.
     * Kotlin remains responsible for the actual segmentation logic.
     */
    payroll_split_day BOOLEAN,
    billing_split_day BOOLEAN,

    is_target_shift BOOLEAN
)
LANGUAGE plpgsql
AS $$
DECLARE

    /*
     * Start date/time of the Shift that triggered recalculation.
     */
v_target_start TIMESTAMP;


    /*
     * Company operational-week configuration.
     */
    v_week_start_day VARCHAR;
    v_week_start_time TIME;


    /*
     * Weekday calculation helpers.
     */
    v_target_day_index INTEGER;
    v_week_start_day_index INTEGER;
    v_days_since_week_start INTEGER;


    /*
     * Calendar representation of the operational week.
     */
    v_week_start DATE;
    v_week_end DATE;


    /*
     * Actual operational-week boundaries.
     *
     * Example:
     *
     * Monday 06:00
     * through
     * next Monday 06:00
     */
    v_week_range_start TIMESTAMP;
    v_week_range_end TIMESTAMP;

BEGIN

    /*
     * =================================================================
     * Target Shift
     * =================================================================
     *
     * Load the Shift that triggered the calculation.
     *
     * company_id is intentionally part of the lookup so another
     * tenant's Shift can never participate in this calculation.
     */
SELECT
    s.start_local_datetime
INTO
    v_target_start
FROM shifts s
WHERE
    s.company_id = p_company_id
  AND s.id = p_shift_id;


/*
 * A calculation cannot continue without the target Shift.
 */
IF v_target_start IS NULL THEN
        RAISE EXCEPTION
            'Shift % was not found for company %',
            p_shift_id,
            p_company_id;
END IF;


    /*
     * =================================================================
     * Company Schedule Settings
     * =================================================================
     *
     * GuardCommand operational weeks are not assumed to start at
     * Monday 00:00.
     *
     * The Company defines:
     *
     * - week_start_day
     * - week_start_time
     *
     * Example:
     *
     * MONDAY 06:00
     */
SELECT
    settings.week_start_day,
    settings.week_start_time
INTO
    v_week_start_day,
    v_week_start_time
FROM company_schedule_settings settings
WHERE
    settings.company_id = p_company_id;


IF v_week_start_day IS NULL THEN
        RAISE EXCEPTION
            'Schedule settings were not found for company %',
            p_company_id;
END IF;


    /*
     * =================================================================
     * Weekday Mapping
     * =================================================================
     *
     * PostgreSQL ISO weekday numbers:
     *
     * Monday    = 1
     * Tuesday   = 2
     * Wednesday = 3
     * Thursday  = 4
     * Friday    = 5
     * Saturday  = 6
     * Sunday    = 7
     */
    v_week_start_day_index :=
        CASE UPPER(v_week_start_day)
            WHEN 'MONDAY' THEN 1
            WHEN 'TUESDAY' THEN 2
            WHEN 'WEDNESDAY' THEN 3
            WHEN 'THURSDAY' THEN 4
            WHEN 'FRIDAY' THEN 5
            WHEN 'SATURDAY' THEN 6
            WHEN 'SUNDAY' THEN 7
            ELSE NULL
END;


    IF v_week_start_day_index IS NULL THEN
        RAISE EXCEPTION
            'Invalid week_start_day: %',
            v_week_start_day;
END IF;


    /*
     * =================================================================
     * Resolve Operational Week
     * =================================================================
     */

    /*
     * Resolve the ISO weekday of the target Shift.
     */
    v_target_day_index :=
        EXTRACT(
            ISODOW
            FROM v_target_start
        )::INTEGER;


    /*
     * Calculate the number of calendar days between the target Shift
     * and the configured operational week-start day.
     */
    v_days_since_week_start :=
        (
            v_target_day_index
            - v_week_start_day_index
            + 7
        ) % 7;


    /*
     * Resolve the calendar date containing the operational-week start.
     */
    v_week_start :=
        v_target_start::DATE
        - v_days_since_week_start;


    /*
     * If the Shift occurs on the configured week-start day but before
     * week_start_time, it still belongs to the previous operational
     * week.
     *
     * Example:
     *
     * Operational week:
     * Monday 06:00
     *
     * Target Shift:
     * Monday 04:00
     *
     * Result:
     * The Shift belongs to the previous week's operational range.
     */
    IF
v_days_since_week_start = 0
        AND v_target_start::TIME < v_week_start_time
    THEN
        v_week_start :=
            v_week_start - 7;
END IF;


    /*
     * Calendar representation.
     */
    v_week_end :=
        v_week_start + 6;


    /*
     * Actual operational range.
     *
     * Start is inclusive.
     * End is exclusive.
     */
    v_week_range_start :=
        v_week_start
        + v_week_start_time;

    v_week_range_end :=
        v_week_range_start
        + INTERVAL '7 days';


    /*
     * =================================================================
     * Shifts To Calculate
     * =================================================================
     *
     * One result row always represents one Shift.
     *
     * Collections such as Breaks and Holidays are represented as JSONB
     * arrays to avoid multiplying Shift rows.
     *
     * The result contains raw inputs only.
     */
RETURN QUERY
SELECT

    /*
     * -------------------------------------------------------------
     * Shift Identity
     * -------------------------------------------------------------
     */
    s.id
        AS shift_id,

    s.company_id,
    s.branch_id,
    s.client_id,
    s.location_id,
    s.employee_id,


    /*
     * -------------------------------------------------------------
     * Employee Payroll Context
     * -------------------------------------------------------------
     *
     * These values are raw inputs for the Kotlin Shift Hours
     * Calculation module.
     *
     * The database intentionally does not decide whether Employee
     * hourly rate or Location pay rate has precedence.
     */
    employee.pay_type
        AS employee_pay_type,

    employee.salary_amount
        AS employee_salary_amount,

    employee.pay_frequency
        AS employee_pay_frequency,

    employee.hourly_rate
        AS employee_hourly_rate,


    /*
     * -------------------------------------------------------------
     * Location Context
     * -------------------------------------------------------------
     */
    location.timezone
        AS location_timezone,

    location.state
        AS location_state,

    location.pay_rate
        AS pay_rate,

    location.bill_rate
        AS bill_rate,


    /*
     * -------------------------------------------------------------
     * Historical Contract
     * -------------------------------------------------------------
     */
    contract.id
        AS contract_id,

    contract_version.id
        AS contract_version_id,

    contract_version.version
        AS contract_version_number,

    contract_version.status
        AS contract_version_status,

    contract_version.effective_date
        AS contract_effective_date,

    contract_version.overtime_multiplier
        AS overtime_multiplier,

    contract_version.double_time_multiplier
        AS double_time_multiplier,


    /*
     * -------------------------------------------------------------
     * Contract Holidays
     * -------------------------------------------------------------
     *
     * Return all Holidays configured on the historical Contract
     * Version.
     *
     * Kotlin will later determine whether and how a Shift overlaps
     * one of these Holidays.
     *
     * The Holiday active flag is included as raw context but is not
     * used here as a filter. This prevents current Holiday status
     * from silently modifying historical calculation input.
     */
    COALESCE(
            (
                SELECT
                    jsonb_agg(
                            jsonb_build_object(
                                    'holidayId',
                                    holiday.id,

                                    'name',
                                    holiday.name,

                                    'date',
                                    holiday.date,

                                    'year',
                                    holiday.year,

                                    'active',
                                    holiday.active,

                                    'rateType',
                                    contract_holiday.rate_type
                            )
                                ORDER BY
                            holiday.date,
                            holiday.id
                    )

                FROM contract_holidays contract_holiday

                         INNER JOIN holidays holiday
                                    ON holiday.id =
                                       contract_holiday.holiday_id

                                        AND holiday.company_id =
                                            s.company_id

                WHERE
                    contract_holiday.company_id =
                    s.company_id

                  AND contract_holiday.contract_version_id =
                      contract_version.id
            ),
            '[]'::JSONB
    ) AS holidays,


    /*
     * -------------------------------------------------------------
     * Overtime Jurisdiction
     * -------------------------------------------------------------
     */
    overtime_state.id
        AS overtime_state_id,

    overtime_state.code
        AS overtime_state_code,

    overtime_state.name
        AS overtime_state_name,


    /*
     * -------------------------------------------------------------
     * Daily Overtime
     * -------------------------------------------------------------
     */
    overtime_settings.daily_ot_active
        AS daily_ot_active,

    overtime_settings.daily_ot_min_hours
        AS daily_ot_min_hours,

    overtime_settings.daily_ot_multiplier
        AS daily_ot_multiplier,


    /*
     * -------------------------------------------------------------
     * Daily Double Overtime
     * -------------------------------------------------------------
     */
    overtime_settings.daily_double_ot_active
        AS daily_double_ot_active,

    overtime_settings.daily_double_ot_min_hours
        AS daily_double_ot_min_hours,

    overtime_settings.daily_double_ot_multiplier
        AS daily_double_ot_multiplier,


    /*
     * -------------------------------------------------------------
     * Weekly Overtime
     * -------------------------------------------------------------
     */
    overtime_settings.weekly_ot_active
        AS weekly_ot_active,

    overtime_settings.weekly_ot_min_hours
        AS weekly_ot_min_hours,

    overtime_settings.weekly_ot_multiplier
        AS weekly_ot_multiplier,


    /*
     * -------------------------------------------------------------
     * Weekly Double Overtime
     * -------------------------------------------------------------
     */
    overtime_settings.weekly_double_ot_active
        AS weekly_double_ot_active,

    overtime_settings.weekly_double_ot_min_hours
        AS weekly_double_ot_min_hours,

    overtime_settings.weekly_double_ot_multiplier
        AS weekly_double_ot_multiplier,


    /*
     * -------------------------------------------------------------
     * Seventh-Day Overtime
     * -------------------------------------------------------------
     */
    overtime_settings.seventh_day_ot_active
        AS seventh_day_ot_active,

    overtime_settings.seventh_day_ot_min_hours
        AS seventh_day_ot_min_hours,

    overtime_settings.seventh_day_ot_multiplier
        AS seventh_day_ot_multiplier,


    /*
     * -------------------------------------------------------------
     * Seventh-Day Double Overtime
     * -------------------------------------------------------------
     */
    overtime_settings.seventh_day_double_ot_active
        AS seventh_day_double_ot_active,

    overtime_settings.seventh_day_double_ot_min_hours
        AS seventh_day_double_ot_min_hours,

    overtime_settings.seventh_day_double_ot_multiplier
        AS seventh_day_double_ot_multiplier,


    /*
     * -------------------------------------------------------------
     * Pyramid Overtime
     * -------------------------------------------------------------
     */
    overtime_settings.allow_pyramid_ot
        AS allow_pyramid_ot,


    /*
     * -------------------------------------------------------------
     * Scheduled Shift
     * -------------------------------------------------------------
     */
    s.start_local_datetime
        AS scheduled_start_local,

    s.end_local_datetime
        AS scheduled_end_local,


    /*
     * -------------------------------------------------------------
     * Actual Attendance
     * -------------------------------------------------------------
     */
    s.employee_clockin_utc
        AS employee_clock_in_utc,

    s.employee_clockout_utc
        AS employee_clock_out_utc,


    /*
     * -------------------------------------------------------------
     * Payroll Time
     * -------------------------------------------------------------
     *
     * Payroll timestamps normally originate from Attendance but
     * can later diverge through Timekeeping corrections.
     */
    s.payroll_clockin_utc
        AS payroll_clock_in_utc,

    s.payroll_clockout_utc
        AS payroll_clock_out_utc,


    /*
     * -------------------------------------------------------------
     * Billing Time
     * -------------------------------------------------------------
     *
     * Billing timestamps can diverge independently from Attendance
     * and Payroll.
     */
    s.billing_clockin_utc
        AS billing_clock_in_utc,

    s.billing_clockout_utc
        AS billing_clock_out_utc,


    /*
     * -------------------------------------------------------------
     * Shift Financial Flags
     * -------------------------------------------------------------
     */
    s.billable_ot,
    s.billable_only,


    /*
     * -------------------------------------------------------------
     * Breaks
     * -------------------------------------------------------------
     *
     * Breaks are returned without applying any calculation rules.
     *
     * Kotlin will interpret payroll_treatment and
     * billing_treatment.
     *
     * Current treatments:
     *
     * NONE
     * BASE
     * WORK
     */
    COALESCE(
            (
                SELECT
                    jsonb_agg(
                            jsonb_build_object(
                                    'breakId',
                                    sb.id,

                                    'breakTypeId',
                                    sb.break_type_id,

                                    'breakTypeCode',
                                    bt.code,

                                    'breakTypeName',
                                    bt.name,

                                    'scheduledStartLocal',
                                    sb.start_local_datetime,

                                    'scheduledEndLocal',
                                    sb.end_local_datetime,

                                    'durationMinutes',
                                    sb.duration_minutes,

                                    'employeeClockInUtc',
                                    sb.employee_clock_in_utc,

                                    'employeeClockOutUtc',
                                    sb.employee_clock_out_utc,

                                    'payrollTreatment',
                                    bt.payroll_treatment,

                                    'billingTreatment',
                                    bt.billing_treatment
                            )
                                ORDER BY
                            sb.start_local_datetime NULLS LAST,
                            sb.id
                    )

                FROM shift_breaks sb

                         INNER JOIN break_types bt
                                    ON bt.id =
                                       sb.break_type_id

                                        AND bt.company_id =
                                            s.company_id

                WHERE
                    sb.shift_id =
                    s.id
            ),
            '[]'::JSONB
    ) AS breaks,


    /*
     * -------------------------------------------------------------
     * Shift State
     * -------------------------------------------------------------
     */
    s.lifecycle_status,
    s.publication_status,


    /*
     * -------------------------------------------------------------
     * Operational Week
     * -------------------------------------------------------------
     */
    v_week_start_day
        AS week_start_day,

    v_week_start_time
        AS week_start_time,

    v_week_start
        AS week_start,

    v_week_end
        AS week_end,

    v_week_range_start
        AS week_range_start,

    v_week_range_end
        AS week_range_end,

    /*
     * -------------------------------------------------------------
     * Daily Splitting Configuration
     * -------------------------------------------------------------
     *
     * PostgreSQL only returns the stored flags.
     *
     * Kotlin will determine the actual local/UTC boundary for each
     * calculation date using the Location timezone.
     */
    settings.payroll_split_day
        AS payroll_split_day,

    settings.billing_split_day
        AS billing_split_day,


    /*
     * -------------------------------------------------------------
     * Target Marker
     * -------------------------------------------------------------
     */
    s.id = p_shift_id
        AS is_target_shift


FROM shifts s

         /*
          * =================================================================
          * Company Schedule Settings
          * =================================================================
          *
          * Used only to expose raw Payroll/Billing split flags.
          */
         INNER JOIN company_schedule_settings settings
                    ON settings.company_id =
                       s.company_id


    /*
     * =================================================================
     * Employee
     * =================================================================
     *
     * employee_id can be NULL for an unassigned Shift, therefore this
     * must remain a LEFT JOIN.
     *
     * Tenant isolation is preserved through company_id.
     */
         LEFT JOIN employees employee
                   ON employee.id =
                      s.employee_id

                       AND employee.company_id =
                           s.company_id


    /*
     * =================================================================
     * Location
     * =================================================================
     */
         INNER JOIN locations location
                    ON location.id =
                       s.location_id

                        AND location.company_id =
                            s.company_id


    /*
     * =================================================================
     * Contract
     * =================================================================
     *
     * Current GuardCommand domain behavior expects one Contract per
     * Client.
     */
         LEFT JOIN contracts contract
                   ON contract.client_id =
                      s.client_id

                       AND contract.company_id =
                           s.company_id


    /*
     * =================================================================
     * Historical Contract Version
     * =================================================================
     *
     * A historical calculation must not blindly use today's ACTIVE
     * Contract Version.
     *
     * Instead, resolve the most recent Contract Version that was
     * already effective when the Shift began.
     *
     * ACTIVE and SUPERSEDED versions may participate.
     * DRAFT versions never participate.
     *
     * effective_date IS NULL is treated only as a fallback.
     */
         LEFT JOIN LATERAL (
    SELECT
        cv.id,
        cv.version,
        cv.status,
        cv.effective_date,
        cv.overtime_multiplier,
        cv.double_time_multiplier

    FROM contract_versions cv

    WHERE
        cv.company_id =
        s.company_id

      AND cv.contract_id =
          contract.id

      AND cv.status IN (
                        'ACTIVE',
                        'SUPERSEDED'
        )

      AND (
        cv.effective_date IS NULL

            OR

        cv.effective_date <=
        s.start_local_datetime::DATE
        )

    ORDER BY

        /*
         * Prefer versions with an explicit effective date.
         */
        CASE
            WHEN cv.effective_date IS NULL
                THEN 1
            ELSE 0
            END,

        /*
         * Most recently effective version first.
         */
        cv.effective_date DESC NULLS LAST,

        /*
         * Deterministic fallback when dates are equal or NULL.
         */
        cv.version DESC

        LIMIT 1

    ) contract_version
ON TRUE


    /*
     * =================================================================
     * US State
     * =================================================================
     *
     * locations.state is textual while overtime_settings references
     * us_states using a UUID.
     *
     * Support both common Location representations:
     *
     * CA
     * California
     *
     * Matching is case-insensitive and ignores surrounding whitespace.
     */
    LEFT JOIN us_states overtime_state
    ON (
    UPPER(
    TRIM(location.state)
    ) =
    UPPER(
    overtime_state.code
    )

    OR

    UPPER(
    TRIM(location.state)
    ) =
    UPPER(
    overtime_state.name
    )
    )


    /*
     * =================================================================
     * Overtime Settings
     * =================================================================
     *
     * Overtime configuration is scoped by Company and State.
     *
     * The settings are returned unchanged as calculation inputs.
     */
    LEFT JOIN overtime_settings overtime_settings
    ON overtime_settings.company_id =
    s.company_id

    AND overtime_settings.state_id =
    overtime_state.id


/*
 * =================================================================
 * Shift Selection
 * =================================================================
 */
WHERE
    s.company_id =
    p_company_id


    /*
     * Cancelled Shifts never participate in calculation.
     */
  AND s.lifecycle_status <>
    'CANCELLED'


    /*
     * Draft Shifts are planning data and do not participate in
     * financial calculations.
     */
  AND s.publication_status IN (
    'DRAFT',
    'PUBLISHED'
    )


  AND (
    /*
     * Always include the Shift that triggered recalculation.
     */
    s.id =
    p_shift_id

   OR

    /*
     * Include the affected Employees' other Shifts within the
     * same operational week.
     *
     * This is particularly important for reassignment:
     *
     * Previous Employee:
     * may lose hours and therefore lose overtime.
     *
     * Current Employee:
     * may gain hours and therefore enter overtime.
     */
    (
    s.employee_id IS NOT NULL

  AND s.employee_id IN (
    p_previous_employee_id,
    p_current_employee_id
    )

  AND s.start_local_datetime >=
    v_week_range_start

  AND s.start_local_datetime <
    v_week_range_end
    )
    )


/*
 * =================================================================
 * Stable Calculation Order
 * =================================================================
 *
 * Kotlin will receive a deterministic result order.
 */
ORDER BY
    s.employee_id NULLS FIRST,
    s.start_local_datetime,
    s.id;

END;
$$;