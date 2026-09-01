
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
     *
     * All calculation timestamps are returned as UTC TIMESTAMPTZ values.
     */
    scheduled_start_utc TIMESTAMPTZ,
    scheduled_end_utc TIMESTAMPTZ,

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

    week_range_start_utc TIMESTAMPTZ,
    week_range_end_utc TIMESTAMPTZ,

    /*
     * UTC day ranges for each independent Shift timeline.
     *
     * Each pair represents the local calendar day containing the
     * corresponding timeline start, already converted to UTC.
     *
     * Cada par representa el día calendario local que contiene el inicio
     * del timeline correspondiente, ya convertido a UTC.
     *
     * Ranges follow [start, end).
     *
     * Los rangos siguen [start, end).
     */
    scheduled_day_start_utc TIMESTAMPTZ,
    scheduled_day_end_utc TIMESTAMPTZ,

    payroll_day_start_utc TIMESTAMPTZ,
    payroll_day_end_utc TIMESTAMPTZ,

    billing_day_start_utc TIMESTAMPTZ,
    billing_day_end_utc TIMESTAMPTZ,

    /*
     * UTC day boundaries that may split calculation timelines.
     *
     * Each JSONB array contains midnight boundaries strictly inside
     * the corresponding interval. Boundaries are already converted
     * from the Location timezone to UTC.
     *
     * Cada arreglo JSONB contiene fronteras de medianoche estrictamente
     * dentro del intervalo correspondiente. Las fronteras ya están
     * convertidas del timezone de la Location a UTC.
     */
    scheduled_day_boundaries_utc JSONB,
    payroll_day_boundaries_utc JSONB,
    billing_day_boundaries_utc JSONB,

    /*
     * UTC operational-week boundaries strictly inside each timeline.
     *
     * These boundaries use the same company operational-week anchor as
     * week_range_start_utc/week_range_end_utc and remain authoritative for
     * Weekly OT and Seventh-Day resets.
     */
    scheduled_week_boundaries_utc JSONB,
    payroll_week_boundaries_utc JSONB,
    billing_week_boundaries_utc JSONB,

    /*
     * Daily splitting configuration.
     *
     * Kotlin decides whether Payroll/Billing day boundaries should
     * actually split the corresponding calculation timeline.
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
     *
     * The Shift table stores Scheduled values in the Location's local
     * wall-clock time.
     */
    v_target_start TIMESTAMP;

    /*
     * IANA timezone of the target Shift Location.
     *
     * It is used by PostgreSQL to resolve local operational-week
     * boundaries into UTC before they are returned to Kotlin.
     */
    v_target_timezone VARCHAR;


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

    /*
     * UTC representation of the operational-week boundaries.
     *
     * Start is inclusive and end is exclusive.
     */
    v_week_range_start_utc TIMESTAMPTZ;
    v_week_range_end_utc TIMESTAMPTZ;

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
    s.start_local_datetime,
    location.timezone
INTO
    v_target_start,
    v_target_timezone
FROM shifts s

         INNER JOIN locations location
                    ON location.id =
                       s.location_id

                        AND location.company_id =
                            s.company_id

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
     * Convert the local operational-week boundaries to UTC once.
     *
     * Kotlin receives the exact Instants and does not reconstruct
     * timezone boundaries.
     */
    v_week_range_start_utc :=
        v_week_range_start
        AT TIME ZONE v_target_timezone;

    v_week_range_end_utc :=
        v_week_range_end
        AT TIME ZONE v_target_timezone;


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

                                    /*
                                     * Holiday interval [start, end)
                                     * already resolved in UTC.
                                     */
                                    'startUtc',
                                    holiday.date::TIMESTAMP
                                        AT TIME ZONE location.timezone,

                                    'endUtc',
                                    (holiday.date + 1)::TIMESTAMP
                                        AT TIME ZONE location.timezone,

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
     *
     * Scheduled values are stored as local wall-clock timestamps.
     * Resolve them to UTC using the Shift Location timezone before
     * exposing them to Kotlin.
     */
    s.start_local_datetime
        AT TIME ZONE location.timezone
        AS scheduled_start_utc,

    s.end_local_datetime
        AT TIME ZONE location.timezone
        AS scheduled_end_utc,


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

                                    'scheduledStartUtc',
                                    CASE
                                        WHEN sb.start_local_datetime IS NULL
                                            THEN NULL
                                        ELSE
                                            sb.start_local_datetime
                                            AT TIME ZONE location.timezone
                                        END,

                                    'scheduledEndUtc',
                                    CASE
                                        WHEN sb.end_local_datetime IS NULL
                                            THEN NULL
                                        ELSE
                                            sb.end_local_datetime
                                            AT TIME ZONE location.timezone
                                        END,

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

    v_week_range_start_utc
        AS week_range_start_utc,

    v_week_range_end_utc
        AS week_range_end_utc,


    /*
     * -------------------------------------------------------------
     * UTC Day Ranges
     * -------------------------------------------------------------
     *
     * These ranges identify the local calendar day containing the start
     * of each independent timeline. PostgreSQL resolves local midnight
     * using the Location timezone and exposes only UTC TIMESTAMPTZ values.
     *
     * Estos rangos identifican el día calendario local que contiene el
     * inicio de cada timeline independiente. PostgreSQL resuelve la
     * medianoche local usando el timezone de la Location y expone
     * únicamente valores TIMESTAMPTZ UTC.
     *
     * The engine can use these values as stable Daily accumulator keys
     * without reconstructing LocalDate or timezone boundaries in Kotlin.
     *
     * El engine puede utilizar estos valores como keys estables para los
     * acumuladores Daily sin reconstruir LocalDate ni fronteras de
     * timezone en Kotlin.
     */

    /*
     * Scheduled day range.
     */
    date_trunc(
        'day',
        s.start_local_datetime
    )
        AT TIME ZONE location.timezone
        AS scheduled_day_start_utc,

    (
        date_trunc(
            'day',
            s.start_local_datetime
        ) + INTERVAL '1 day'
    )
        AT TIME ZONE location.timezone
        AS scheduled_day_end_utc,


    /*
     * Payroll day range.
     *
     * Payroll can intentionally differ from Scheduled.
     *
     * Payroll puede diferir intencionalmente de Scheduled.
     */
    CASE
        WHEN s.payroll_clockin_utc IS NULL
            THEN NULL
        ELSE
            date_trunc(
                'day',
                s.payroll_clockin_utc
                    AT TIME ZONE location.timezone
            )
                AT TIME ZONE location.timezone
        END
        AS payroll_day_start_utc,

    CASE
        WHEN s.payroll_clockin_utc IS NULL
            THEN NULL
        ELSE
            (
                date_trunc(
                    'day',
                    s.payroll_clockin_utc
                        AT TIME ZONE location.timezone
                ) + INTERVAL '1 day'
            )
                AT TIME ZONE location.timezone
        END
        AS payroll_day_end_utc,


    /*
     * Billing day range.
     *
     * Billing can intentionally differ from both Scheduled and Payroll.
     *
     * Billing puede diferir intencionalmente tanto de Scheduled como de
     * Payroll.
     */
    CASE
        WHEN s.billing_clockin_utc IS NULL
            THEN NULL
        ELSE
            date_trunc(
                'day',
                s.billing_clockin_utc
                    AT TIME ZONE location.timezone
            )
                AT TIME ZONE location.timezone
        END
        AS billing_day_start_utc,

    CASE
        WHEN s.billing_clockin_utc IS NULL
            THEN NULL
        ELSE
            (
                date_trunc(
                    'day',
                    s.billing_clockin_utc
                        AT TIME ZONE location.timezone
                ) + INTERVAL '1 day'
            )
                AT TIME ZONE location.timezone
        END
        AS billing_day_end_utc,


    /*
     * -------------------------------------------------------------
     * UTC Day Boundaries
     * -------------------------------------------------------------
     *
     * PostgreSQL resolves local midnight boundaries using the Location
     * timezone. Kotlin only consumes the resulting UTC Instants.
     *
     * Boundaries are strictly inside each interval. The interval start
     * and end themselves are not duplicated here.
     */

    /*
     * Scheduled timeline boundaries.
     */
    COALESCE(
        (
            SELECT
                jsonb_agg(
                    boundary.local_midnight
                    AT TIME ZONE location.timezone
                    ORDER BY boundary.local_midnight
                )

            FROM generate_series(
                     date_trunc(
                         'day',
                         s.start_local_datetime
                     ) + INTERVAL '1 day',

                     date_trunc(
                         'day',
                         s.end_local_datetime
                     ),

                     INTERVAL '1 day'
                 ) AS boundary(local_midnight)

            WHERE
                boundary.local_midnight <
                s.end_local_datetime
        ),
        '[]'::JSONB
    ) AS scheduled_day_boundaries_utc,


    /*
     * Payroll timeline boundaries.
     */
    CASE
        WHEN
            s.payroll_clockin_utc IS NULL
            OR s.payroll_clockout_utc IS NULL
            OR s.payroll_clockout_utc <= s.payroll_clockin_utc
        THEN
            '[]'::JSONB

        ELSE
            COALESCE(
                (
                    SELECT
                        jsonb_agg(
                            boundary.local_midnight
                            AT TIME ZONE location.timezone
                            ORDER BY boundary.local_midnight
                        )

                    FROM generate_series(
                             date_trunc(
                                 'day',
                                 s.payroll_clockin_utc
                                 AT TIME ZONE location.timezone
                             ) + INTERVAL '1 day',

                             date_trunc(
                                 'day',
                                 s.payroll_clockout_utc
                                 AT TIME ZONE location.timezone
                             ),

                             INTERVAL '1 day'
                         ) AS boundary(local_midnight)

                    WHERE
                        boundary.local_midnight <
                        (
                            s.payroll_clockout_utc
                            AT TIME ZONE location.timezone
                        )
                ),
                '[]'::JSONB
            )
        END
        AS payroll_day_boundaries_utc,


    /*
     * Billing timeline boundaries.
     */
    CASE
        WHEN
            s.billing_clockin_utc IS NULL
            OR s.billing_clockout_utc IS NULL
            OR s.billing_clockout_utc <= s.billing_clockin_utc
        THEN
            '[]'::JSONB

        ELSE
            COALESCE(
                (
                    SELECT
                        jsonb_agg(
                            boundary.local_midnight
                            AT TIME ZONE location.timezone
                            ORDER BY boundary.local_midnight
                        )

                    FROM generate_series(
                             date_trunc(
                                 'day',
                                 s.billing_clockin_utc
                                 AT TIME ZONE location.timezone
                             ) + INTERVAL '1 day',

                             date_trunc(
                                 'day',
                                 s.billing_clockout_utc
                                 AT TIME ZONE location.timezone
                             ),

                             INTERVAL '1 day'
                         ) AS boundary(local_midnight)

                    WHERE
                        boundary.local_midnight <
                        (
                            s.billing_clockout_utc
                            AT TIME ZONE location.timezone
                        )
                ),
                '[]'::JSONB
            )
        END
        AS billing_day_boundaries_utc,


    /*
     * -------------------------------------------------------------
     * UTC Operational-Week Boundaries
     * -------------------------------------------------------------
     *
     * PostgreSQL is the only layer that creates week boundaries. Kotlin
     * consumes these UTC Instants and resets Weekly/Seventh-Day scopes.
     */

    COALESCE(
        (
            SELECT jsonb_agg(
                boundary.local_week_start
                    AT TIME ZONE v_target_timezone
                ORDER BY boundary.local_week_start
            )
            FROM generate_series(
                v_week_range_end,
                s.end_local_datetime,
                INTERVAL '7 days'
            ) AS boundary(local_week_start)
            WHERE boundary.local_week_start > s.start_local_datetime
              AND boundary.local_week_start < s.end_local_datetime
        ),
        '[]'::JSONB
    ) AS scheduled_week_boundaries_utc,

    CASE
        WHEN s.payroll_clockin_utc IS NULL
          OR s.payroll_clockout_utc IS NULL
          OR s.payroll_clockout_utc <= s.payroll_clockin_utc
        THEN '[]'::JSONB
        ELSE COALESCE(
            (
                SELECT jsonb_agg(
                    boundary.local_week_start
                        AT TIME ZONE v_target_timezone
                    ORDER BY boundary.local_week_start
                )
                FROM generate_series(
                    v_week_range_end,
                    s.payroll_clockout_utc AT TIME ZONE v_target_timezone,
                    INTERVAL '7 days'
                ) AS boundary(local_week_start)
                WHERE boundary.local_week_start >
                      (s.payroll_clockin_utc AT TIME ZONE v_target_timezone)
                  AND boundary.local_week_start <
                      (s.payroll_clockout_utc AT TIME ZONE v_target_timezone)
            ),
            '[]'::JSONB
        )
    END AS payroll_week_boundaries_utc,

    CASE
        WHEN s.billing_clockin_utc IS NULL
          OR s.billing_clockout_utc IS NULL
          OR s.billing_clockout_utc <= s.billing_clockin_utc
        THEN '[]'::JSONB
        ELSE COALESCE(
            (
                SELECT jsonb_agg(
                    boundary.local_week_start
                        AT TIME ZONE v_target_timezone
                    ORDER BY boundary.local_week_start
                )
                FROM generate_series(
                    v_week_range_end,
                    s.billing_clockout_utc AT TIME ZONE v_target_timezone,
                    INTERVAL '7 days'
                ) AS boundary(local_week_start)
                WHERE boundary.local_week_start >
                      (s.billing_clockin_utc AT TIME ZONE v_target_timezone)
                  AND boundary.local_week_start <
                      (s.billing_clockout_utc AT TIME ZONE v_target_timezone)
            ),
            '[]'::JSONB
        )
    END AS billing_week_boundaries_utc,


    /*
     * -------------------------------------------------------------
     * Daily Splitting Configuration
     * -------------------------------------------------------------
     *
     * PostgreSQL returns both the stored flags and the UTC boundaries.
     *
     * Kotlin only decides whether the boundaries must be applied to
     * Payroll or Billing segmentation.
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

  AND (
        s.start_local_datetime
        AT TIME ZONE location.timezone
      ) >=
      v_week_range_start_utc

  AND (
        s.start_local_datetime
        AT TIME ZONE location.timezone
      ) <
      v_week_range_end_utc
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
    (
        s.start_local_datetime
        AT TIME ZONE location.timezone
    ),
    s.id;

END;
$$;
