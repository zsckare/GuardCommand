package com.modules.schedule.shift.hours_calculation

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * Resolves Contract Holidays into exact UTC windows and determines their
 * intersection with Payroll and Billing Shift intervals.
 *
 * A Holiday stored as:
 *
 * 2026-12-25
 *
 * represents a CIVIL DATE in the Location timezone.
 *
 * It must never be interpreted directly as:
 *
 * 2026-12-25T00:00:00Z
 *
 * Instead:
 *
 * Holiday LocalDate
 *      ↓
 * Location ZoneId
 *      ↓
 * Local start of day
 *      ↓
 * Local start of next day
 *      ↓
 * UTC [start, end)
 *
 * The end is intentionally EXCLUSIVE.
 *
 * Example:
 *
 * [2026-12-25T00:00 local, 2026-12-26T00:00 local)
 *
 * This avoids artificial values such as 23:59:59 and preserves exact
 * second/millisecond/nanosecond boundary semantics.
 */
class ShiftHoursCalculationHolidayResolver {

    /**
     * Resolves Holiday intersections for one Payroll Shift.
     *
     * Actual Payroll calculations use the authoritative Payroll UTC clocks.
     * Projected Payroll calculations convert the scheduled local interval
     * into UTC using the Shift Location timezone.
     */
    fun resolvePayroll(
        shift:
        ShiftHoursCalculationPayrollDailyShiftResult,
    ): ShiftHoursCalculationHolidayResolution {

        val shiftInterval =
            resolveEffectiveShiftUtcInterval(
                input =
                    shift.input,

                interval =
                    shift.interval,
            )

        return resolve(
            input =
                shift.input,

            shiftInterval =
                shiftInterval,
        )
    }

    /**
     * Resolves Holiday intersections for one Billing Shift.
     *
     * Actual Billing calculations use the authoritative Billing UTC clocks.
     * Projected Billing calculations convert the scheduled local interval
     * into UTC using the Shift Location timezone.
     */
    fun resolveBilling(
        shift:
        ShiftHoursCalculationBillingDailyShiftResult,
    ): ShiftHoursCalculationHolidayResolution {

        val shiftInterval =
            resolveEffectiveShiftUtcInterval(
                input =
                    shift.input,

                interval =
                    shift.interval,
            )

        return resolve(
            input =
                shift.input,

            shiftInterval =
                shiftInterval,
        )
    }

    /**
     * Generic resolver once the authoritative Shift UTC interval is known.
     */
    private fun resolve(
        input:
        ShiftHoursCalculationInput,

        shiftInterval:
        ShiftHoursCalculationUtcInterval,
    ): ShiftHoursCalculationHolidayResolution {

        val zoneId =
            resolveLocationZoneId(
                input
            )

        val windows =
            input.holidays
                .map { holiday ->

                    createHolidayWindow(
                        holiday =
                            holiday,

                        zoneId =
                            zoneId,
                    )
                }
                .sortedWith(
                    compareBy<
                            ShiftHoursCalculationHolidayWindow
                            > {
                        it.startUtc
                    }.thenBy {
                        it.holidayId.toString()
                    }
                )

        val intersections =
            windows
                .mapNotNull { holidayWindow ->

                    intersect(
                        shiftInterval =
                            shiftInterval,

                        holidayWindow =
                            holidayWindow,
                    )
                }

        validateIntersections(
            shiftId =
                input.shiftId,

            shiftInterval =
                shiftInterval,

            intersections =
                intersections,
        )

        return ShiftHoursCalculationHolidayResolution(
            shiftId =
                input.shiftId,

            shiftInterval =
                shiftInterval,

            holidayWindows =
                windows,

            intersections =
                intersections,
        )
    }

    /**
     * Builds the UTC interval used by Holiday comparison.
     *
     * IMPORTANT:
     *
     * Actual Shift clocks are already UTC Instants. They must be used
     * directly instead of converting LocalDateTime back into UTC.
     *
     * This prevents ambiguity around DST transitions.
     */
    private fun resolveEffectiveShiftUtcInterval(
        input:
        ShiftHoursCalculationInput,

        interval:
        ShiftHoursCalculationTimeInterval,
    ): ShiftHoursCalculationUtcInterval {

        return when (
            interval.source
        ) {

            ShiftHoursCalculationTimeSource
                .PAYROLL_CLOCKS -> {

                val startUtc =
                    requireNotNull(
                        input.payrollClockInUtc
                    ) {
                        "Shift '${input.shiftId}' uses PAYROLL_CLOCKS but payroll clock-in is missing."
                    }

                val endUtc =
                    requireNotNull(
                        input.payrollClockOutUtc
                    ) {
                        "Shift '${input.shiftId}' uses PAYROLL_CLOCKS but payroll clock-out is missing."
                    }

                createUtcInterval(
                    shiftId =
                        input.shiftId,

                    startUtc =
                        startUtc,

                    endUtcExclusive =
                        endUtc,

                    source =
                        ShiftHoursCalculationTimeSource
                            .PAYROLL_CLOCKS,
                )
            }

            ShiftHoursCalculationTimeSource
                .BILLING_CLOCKS -> {

                val startUtc =
                    requireNotNull(
                        input.billingClockInUtc
                    ) {
                        "Shift '${input.shiftId}' uses BILLING_CLOCKS but billing clock-in is missing."
                    }

                val endUtc =
                    requireNotNull(
                        input.billingClockOutUtc
                    ) {
                        "Shift '${input.shiftId}' uses BILLING_CLOCKS but billing clock-out is missing."
                    }

                createUtcInterval(
                    shiftId =
                        input.shiftId,

                    startUtc =
                        startUtc,

                    endUtcExclusive =
                        endUtc,

                    source =
                        ShiftHoursCalculationTimeSource
                            .BILLING_CLOCKS,
                )
            }

            ShiftHoursCalculationTimeSource
                .SCHEDULED -> {

                /*
                 * Scheduled Shift values are stored as local date/time
                 * calculation inputs.
                 *
                 * Resolve them using the Location timezone for this exact
                 * date. ZoneId handles DST rules for us.
                 */
                val zoneId =
                    resolveLocationZoneId(
                        input
                    )

                val startUtc =
                    interval
                        .startLocal
                        .atZone(
                            zoneId
                        )
                        .toInstant()

                val endUtc =
                    interval
                        .endLocal
                        .atZone(
                            zoneId
                        )
                        .toInstant()

                createUtcInterval(
                    shiftId =
                        input.shiftId,

                    startUtc =
                        startUtc,

                    endUtcExclusive =
                        endUtc,

                    source =
                        ShiftHoursCalculationTimeSource
                            .SCHEDULED,
                )
            }
        }
    }

    /**
     * Converts one Holiday LocalDate to its exact UTC window.
     *
     * We intentionally calculate both boundaries independently using the
     * Location ZoneId.
     *
     * This means a Holiday does not have to be exactly 86,400 seconds.
     * DST transition days can legitimately contain 23 or 25 hours.
     */
    private fun createHolidayWindow(
        holiday:
        ShiftHoursHolidayInput,

        zoneId:
        ZoneId,
    ): ShiftHoursCalculationHolidayWindow {

        val startUtc =
            holiday
                .date
                .atStartOfDay(
                    zoneId
                )
                .toInstant()

        val endUtcExclusive =
            holiday
                .date
                .plusDays(1)
                .atStartOfDay(
                    zoneId
                )
                .toInstant()

        require(
            endUtcExclusive >
                    startUtc
        ) {
            "Holiday '${holiday.holidayId}' produced an invalid UTC window."
        }

        return ShiftHoursCalculationHolidayWindow(
            holidayId =
                holiday.holidayId,

            name =
                holiday.name,

            date =
                holiday.date,

            year =
                holiday.year,

            active =
                holiday.active,

            rateType =
                holiday.rateType,

            locationTimezone =
                zoneId.id,

            startUtc =
                startUtc,

            endUtcExclusive =
                endUtcExclusive,
        )
    }

    /**
     * Determines whether the effective Shift interval overlaps the Holiday.
     *
     * Half-open interval rule:
     *
     * shift.start < holiday.end
     * AND
     * shift.end > holiday.start
     */
    private fun intersect(
        shiftInterval:
        ShiftHoursCalculationUtcInterval,

        holidayWindow:
        ShiftHoursCalculationHolidayWindow,
    ): ShiftHoursCalculationHolidayIntersection? {

        if (
            shiftInterval.startUtc >=
            holidayWindow.endUtcExclusive ||
            shiftInterval.endUtcExclusive <=
            holidayWindow.startUtc
        ) {
            return null
        }

        val intersectionStart =
            maxOf(
                shiftInterval.startUtc,
                holidayWindow.startUtc,
            )

        val intersectionEnd =
            minOf(
                shiftInterval.endUtcExclusive,
                holidayWindow.endUtcExclusive,
            )

        if (
            intersectionEnd <=
            intersectionStart
        ) {
            return null
        }

        val durationSeconds =
            Duration
                .between(
                    intersectionStart,
                    intersectionEnd,
                )
                .seconds

        require(
            durationSeconds > 0L
        ) {
            "Holiday intersection must contain at least one second."
        }

        return ShiftHoursCalculationHolidayIntersection(
            holiday =
                holidayWindow,

            startUtc =
                intersectionStart,

            endUtcExclusive =
                intersectionEnd,

            durationSeconds =
                durationSeconds,

            coversEntireShift =
                intersectionStart ==
                        shiftInterval.startUtc &&
                        intersectionEnd ==
                        shiftInterval.endUtcExclusive,

            coversEntireHoliday =
                intersectionStart ==
                        holidayWindow.startUtc &&
                        intersectionEnd ==
                        holidayWindow.endUtcExclusive,
        )
    }

    private fun createUtcInterval(
        shiftId:
        UUID,

        startUtc:
        Instant,

        endUtcExclusive:
        Instant,

        source:
        ShiftHoursCalculationTimeSource,
    ): ShiftHoursCalculationUtcInterval {

        require(
            endUtcExclusive >
                    startUtc
        ) {
            "Shift '$shiftId' has an invalid UTC interval."
        }

        return ShiftHoursCalculationUtcInterval(
            startUtc =
                startUtc,

            endUtcExclusive =
                endUtcExclusive,

            source =
                source,
        )
    }

    private fun resolveLocationZoneId(
        input:
        ShiftHoursCalculationInput,
    ): ZoneId {

        val timezone =
            input.locationTimezone
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }
                ?: error(
                    "Shift '${input.shiftId}' does not have a Location timezone."
                )

        return try {

            ZoneId.of(
                timezone
            )

        } catch (
            exception:
            Exception
        ) {

            throw IllegalStateException(
                "Shift '${input.shiftId}' has invalid Location timezone '$timezone'.",
                exception,
            )
        }
    }

    private fun validateIntersections(
        shiftId:
        UUID,

        shiftInterval:
        ShiftHoursCalculationUtcInterval,

        intersections:
        List<
                ShiftHoursCalculationHolidayIntersection
                >,
    ) {

        for (
        intersection in
        intersections
        ) {

            require(
                intersection.startUtc >=
                        shiftInterval.startUtc
            ) {
                "Holiday intersection for Shift '$shiftId' starts before the Shift."
            }

            require(
                intersection.endUtcExclusive <=
                        shiftInterval.endUtcExclusive
            ) {
                "Holiday intersection for Shift '$shiftId' ends after the Shift."
            }

            require(
                intersection.endUtcExclusive >
                        intersection.startUtc
            ) {
                "Holiday intersection for Shift '$shiftId' is invalid."
            }
        }
    }
}

/**
 * Effective Shift interval represented entirely in UTC.
 *
 * All intervals in Shift Hours Calculation use half-open semantics:
 *
 * [startUtc, endUtcExclusive)
 */
data class ShiftHoursCalculationUtcInterval(
    val startUtc:
    Instant,

    val endUtcExclusive:
    Instant,

    val source:
    ShiftHoursCalculationTimeSource,
) {

    val durationSeconds: Long
        get() =
            Duration
                .between(
                    startUtc,
                    endUtcExclusive,
                )
                .seconds
}

/**
 * One Contract Holiday resolved from a Location-local date into UTC.
 */
data class ShiftHoursCalculationHolidayWindow(
    val holidayId:
    UUID,

    val name:
    String,

    val date:
    LocalDate,

    val year:
    Int,

    /**
     * Preserved exactly as returned by the historical Contract Holiday
     * input. The resolver intentionally does not filter by this flag.
     */
    val active:
    Boolean,

    val rateType:
    String,

    val locationTimezone:
    String,

    val startUtc:
    Instant,

    val endUtcExclusive:
    Instant,
) {

    val durationSeconds: Long
        get() =
            Duration
                .between(
                    startUtc,
                    endUtcExclusive,
                )
                .seconds
}

/**
 * Exact UTC portion where one Shift and one Holiday overlap.
 */
data class ShiftHoursCalculationHolidayIntersection(
    val holiday:
    ShiftHoursCalculationHolidayWindow,

    val startUtc:
    Instant,

    val endUtcExclusive:
    Instant,

    val durationSeconds:
    Long,

    /**
     * True when the complete effective Shift is inside this Holiday.
     */
    val coversEntireShift:
    Boolean,

    /**
     * True when the Shift covers the complete Holiday UTC window.
     */
    val coversEntireHoliday:
    Boolean,
)

/**
 * Holiday resolution for one effective Payroll or Billing Shift interval.
 */
data class ShiftHoursCalculationHolidayResolution(
    val shiftId:
    UUID,

    val shiftInterval:
    ShiftHoursCalculationUtcInterval,

    val holidayWindows:
    List<
            ShiftHoursCalculationHolidayWindow
            >,

    val intersections:
    List<
            ShiftHoursCalculationHolidayIntersection
            >,
) {

    val hasHoliday:
            Boolean
        get() =
            intersections.isNotEmpty()

    val holidaySeconds:
            Long
        get() =
            intersections.sumOf {
                it.durationSeconds
            }
}