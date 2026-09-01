package com.modules.schedule.shift.hours_calculation

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/**
 * Applies Holiday information over the already calculated:
 *
 * Daily OT
 *      ↓
 * Weekly OT
 *      ↓
 * Seventh-Day OT
 *      ↓
 * Holiday overlay
 *
 * Holiday classification does NOT replace any overtime classification.
 *
 * A second may therefore conceptually be:
 *
 * - Daily OT
 * - Weekly OT
 * - Seventh-Day OT
 * - Holiday
 *
 * at the same time.
 *
 * The monetary/consolidation stage will later decide which rates or
 * premiums apply according to the Holiday rate type and pyramid rules.
 *
 * Internal temporal unit: SECOND.
 */
class ShiftHoursCalculationHolidayClassifier(
    private val holidayResolver:
    ShiftHoursCalculationHolidayResolver =
        ShiftHoursCalculationHolidayResolver(),
) {

    /**
     * Applies Holiday overlays to one Payroll Employee Week.
     */
    fun classifyPayroll(
        week:
        ShiftHoursCalculationPayrollSeventhDayResult,
    ): ShiftHoursCalculationPayrollHolidayResult {

        val results =
            week.shifts.map { shift ->

                val dailyShift =
                    shift
                        .weeklyShift
                        .dailyShift

                val holidayResolution =
                    holidayResolver
                        .resolvePayroll(
                            dailyShift
                        )

                val classification =
                    classifyShift(
                        shiftId =
                            shift.shiftId,

                        input =
                            dailyShift.input,

                        seventhDay =
                            shift.seventhDay,

                        holidayResolution =
                            holidayResolution,
                    )

                ShiftHoursCalculationPayrollHolidayShiftResult(
                    shiftId =
                        shift.shiftId,

                    seventhDayShift =
                        shift,

                    holiday =
                        classification,
                )
            }

        return ShiftHoursCalculationPayrollHolidayResult(
            employeeId =
                week.employeeId,

            weekRangeStart =
                week.weekRangeStart,

            weekRangeEnd =
                week.weekRangeEnd,

            seventhDayQualification =
                week.qualification,

            shifts =
                results,
        )
    }

    /**
     * Applies Holiday overlays to one Billing Employee + Client Week.
     */
    fun classifyBilling(
        week:
        ShiftHoursCalculationBillingSeventhDayResult,
    ): ShiftHoursCalculationBillingHolidayResult {

        val results =
            week.shifts.map { shift ->

                val dailyShift =
                    shift
                        .weeklyShift
                        .dailyShift

                val holidayResolution =
                    holidayResolver
                        .resolveBilling(
                            dailyShift
                        )

                val classification =
                    classifyShift(
                        shiftId =
                            shift.shiftId,

                        input =
                            dailyShift.input,

                        seventhDay =
                            shift.seventhDay,

                        holidayResolution =
                            holidayResolution,
                    )

                ShiftHoursCalculationBillingHolidayShiftResult(
                    shiftId =
                        shift.shiftId,

                    seventhDayShift =
                        shift,

                    holiday =
                        classification,
                )
            }

        return ShiftHoursCalculationBillingHolidayResult(
            employeeId =
                week.employeeId,

            clientId =
                week.clientId,

            weekRangeStart =
                week.weekRangeStart,

            weekRangeEnd =
                week.weekRangeEnd,

            seventhDayQualification =
                week.qualification,

            shifts =
                results,
        )
    }

    /**
     * Applies Holiday classification to one unassigned Billing Shift.
     *
     * Holiday classification does not require an Employee.
     *
     * It depends on:
     *
     * - Contract Holiday configuration,
     * - Location timezone,
     * - effective Billing interval.
     *
     * Daily / Weekly / Seventh-Day classifications are preserved exactly as
     * received. The Shift simply gains its Holiday overlays.
     */
    fun classifyUnassignedBillingShift(
        shift:
        ShiftHoursCalculationBillingSeventhDayShiftResult,
    ): ShiftHoursCalculationBillingHolidayShiftResult {

        val dailyShift =
            shift
                .weeklyShift
                .dailyShift

        require(
            dailyShift.input.employeeId == null
        ) {
            "classifyUnassignedBillingShift requires an unassigned Shift."
        }

        require(
            !dailyShift.overtimeEligible
        ) {
            "An unassigned Billing Shift cannot be overtime eligible."
        }

        /*
         * Holiday resolution already knows how to determine the authoritative
         * Billing UTC interval.
         *
         * Actual Billing clocks are used when available; otherwise the scheduled
         * local interval is projected through the Location timezone.
         */
        val holidayResolution =
            holidayResolver
                .resolveBilling(
                    dailyShift
                )

        val classification =
            classifyShift(
                shiftId =
                    shift.shiftId,

                input =
                    dailyShift.input,

                seventhDay =
                    shift.seventhDay,

                holidayResolution =
                    holidayResolution,
            )

        return ShiftHoursCalculationBillingHolidayShiftResult(
            shiftId =
                shift.shiftId,

            seventhDayShift =
                shift,

            holiday =
                classification,
        )
    }
    /**
     * Projects every Holiday UTC intersection onto the already existing
     * calculation timeline segments.
     *
     * Holiday boundaries remain authoritative in UTC.
     */
    private fun classifyShift(
        shiftId:
        UUID,

        input:
        ShiftHoursCalculationInput,

        seventhDay:
        ShiftHoursCalculationSeventhDayShiftClassification,

        holidayResolution:
        ShiftHoursCalculationHolidayResolution,
    ): ShiftHoursCalculationHolidayShiftClassification {

        val zoneId =
            resolveLocationZoneId(
                input
            )

        val classifiedSegments =
            seventhDay
                .segments
                .sortedWith(
                    compareBy<
                            ShiftHoursCalculationSeventhDaySegment
                            > {
                        it.startLocal
                    }.thenBy {
                        it.endLocal
                    }
                )
                .map { segment ->

                    classifySegment(
                        shiftId =
                            shiftId,

                        segment =
                            segment,

                        zoneId =
                            zoneId,

                        shiftUtcInterval =
                            holidayResolution.shiftInterval,

                        holidayIntersections =
                            holidayResolution.intersections,
                    )
                }

        return ShiftHoursCalculationHolidayShiftClassification(
            shiftId =
                shiftId,

            holidayResolution =
                holidayResolution,

            segments =
                classifiedSegments,
        )
    }

    /**
     * Resolves one existing timeline segment into UTC and calculates the
     * exact Holiday overlap inside that segment.
     *
     * The resulting Holiday range is stored as a segment-local offset:
     *
     * [startOffsetSeconds, endOffsetSeconds)
     *
     * Example:
     *
     * segment:
     * 22:00 → 02:00
     *
     * Holiday begins after two hours:
     *
     * [7200, 14400)
     */
    private fun classifySegment(
        shiftId:
        UUID,

        segment:
        ShiftHoursCalculationSeventhDaySegment,

        zoneId:
        ZoneId,

        shiftUtcInterval:
        ShiftHoursCalculationUtcInterval,

        holidayIntersections:
        List<ShiftHoursCalculationHolidayIntersection>,
    ): ShiftHoursCalculationHolidaySegment {

        val segmentUtcInterval =
            resolveSegmentUtcInterval(
                shiftId =
                    shiftId,

                segment =
                    segment,

                zoneId =
                    zoneId,

                shiftUtcInterval =
                    shiftUtcInterval,
            )

        val overlays =
            holidayIntersections
                .mapNotNull { intersection ->

                    createHolidayOverlay(
                        segmentUtcInterval =
                            segmentUtcInterval,

                        holidayIntersection =
                            intersection,
                    )
                }
                .sortedWith(
                    compareBy<
                            ShiftHoursCalculationHolidayOverlay
                            > {
                        it.range.startOffsetSeconds
                    }.thenBy {
                        it.holiday.holidayId.toString()
                    }
                )

        return ShiftHoursCalculationHolidaySegment(
            calculationDay =
                segment.calculationDay,

            startLocal =
                segment.startLocal,

            endLocal =
                segment.endLocal,

            segmentStartUtc =
                segmentUtcInterval.startUtc,

            segmentEndUtcExclusive =
                segmentUtcInterval.endUtcExclusive,

            dailyRegularSeconds =
                segment.dailyRegularSeconds,

            dailyOvertimeSeconds =
                segment.dailyOvertimeSeconds,

            dailyDoubleOvertimeSeconds =
                segment.dailyDoubleOvertimeSeconds,

            baseSeconds =
                segment.baseSeconds,

            excludedSeconds =
                segment.excludedSeconds,

            weeklyOvertimeRange =
                segment.weeklyOvertimeRange,

            weeklyDoubleOvertimeRange =
                segment.weeklyDoubleOvertimeRange,

            seventhDayOvertimeRanges =
                segment.seventhDayOvertimeRanges,

            seventhDayDoubleOvertimeRanges =
                segment.seventhDayDoubleOvertimeRanges,

            holidayOverlays =
                overlays,

            allowPyramidOvertime =
                segment.allowPyramidOvertime,
        )
    }

    /**
     * Converts a calculation timeline segment into a UTC window.
     *
     * Holiday comparison itself remains UTC-only after this point.
     */
    private fun resolveSegmentUtcInterval(
        shiftId:
        UUID,

        segment:
        ShiftHoursCalculationSeventhDaySegment,

        zoneId:
        ZoneId,

        shiftUtcInterval:
        ShiftHoursCalculationUtcInterval,
    ): ShiftHoursCalculationUtcInterval {

        val startUtc =
            segment
                .startLocal
                .atZone(
                    zoneId
                )
                .toInstant()

        val endUtc =
            segment
                .endLocal
                .atZone(
                    zoneId
                )
                .toInstant()

        require(
            endUtc >
                    startUtc
        ) {
            "Shift '$shiftId' produced an invalid Holiday segment UTC interval."
        }

        /*
         * A timeline segment must remain inside the effective Shift interval.
         *
         * This validation is particularly useful because Holiday processing
         * must never manufacture time outside the authoritative Shift clocks.
         */
        require(
            startUtc >=
                    shiftUtcInterval.startUtc
        ) {
            "Shift '$shiftId' Holiday segment begins before the effective Shift."
        }

        require(
            endUtc <=
                    shiftUtcInterval.endUtcExclusive
        ) {
            "Shift '$shiftId' Holiday segment ends after the effective Shift."
        }

        val utcDurationSeconds =
            Duration
                .between(
                    startUtc,
                    endUtc,
                )
                .seconds

        val classifiedDurationSeconds =
            Math.addExact(
                Math.addExact(
                    Math.addExact(
                        segment.dailyRegularSeconds,
                        segment.dailyOvertimeSeconds,
                    ),
                    segment.dailyDoubleOvertimeSeconds,
                ),
                Math.addExact(
                    segment.baseSeconds,
                    segment.excludedSeconds,
                ),
            )

        require(
            utcDurationSeconds ==
                    classifiedDurationSeconds
        ) {
            "Shift '$shiftId' Holiday segment duration mismatch. " +
                    "UTC duration=$utcDurationSeconds seconds, " +
                    "classified duration=$classifiedDurationSeconds seconds."
        }

        return ShiftHoursCalculationUtcInterval(
            startUtc =
                startUtc,

            endUtcExclusive =
                endUtc,

            source =
                shiftUtcInterval.source,
        )
    }

    /**
     * Creates one exact Holiday overlay inside a timeline segment.
     */
    private fun createHolidayOverlay(
        segmentUtcInterval:
        ShiftHoursCalculationUtcInterval,

        holidayIntersection:
        ShiftHoursCalculationHolidayIntersection,
    ): ShiftHoursCalculationHolidayOverlay? {

        val overlapStart =
            maxOf(
                segmentUtcInterval.startUtc,
                holidayIntersection.startUtc,
            )

        val overlapEnd =
            minOf(
                segmentUtcInterval.endUtcExclusive,
                holidayIntersection.endUtcExclusive,
            )

        if (
            overlapEnd <=
            overlapStart
        ) {
            return null
        }

        val startOffsetSeconds =
            Duration
                .between(
                    segmentUtcInterval.startUtc,
                    overlapStart,
                )
                .seconds

        val endOffsetSeconds =
            Duration
                .between(
                    segmentUtcInterval.startUtc,
                    overlapEnd,
                )
                .seconds

        return ShiftHoursCalculationHolidayOverlay(
            holiday =
                holidayIntersection.holiday,

            range =
                ShiftHoursCalculationSecondRange(
                    startOffsetSeconds =
                        startOffsetSeconds,

                    endOffsetSeconds =
                        endOffsetSeconds,
                ),

            startUtc =
                overlapStart,

            endUtcExclusive =
                overlapEnd,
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
}

/**
 * One Holiday intersecting one calculation segment.
 *
 * range is relative to segmentStartUtc.
 */
data class ShiftHoursCalculationHolidayOverlay(
    val holiday:
    ShiftHoursCalculationHolidayWindow,

    val range:
    ShiftHoursCalculationSecondRange,

    val startUtc:
    Instant,

    val endUtcExclusive:
    Instant,
) {

    val durationSeconds:
            Long
        get() =
            range.durationSeconds

    val rateType:
            String
        get() =
            holiday.rateType
}

/**
 * Final segment after Holiday projection.
 *
 * All previous classifications remain intact.
 */
data class ShiftHoursCalculationHolidaySegment(
    val calculationDay:
    java.time.LocalDate,

    val startLocal:
    LocalDateTime,

    val endLocal:
    LocalDateTime,

    val segmentStartUtc:
    Instant,

    val segmentEndUtcExclusive:
    Instant,

    /*
     * Daily classification.
     */
    val dailyRegularSeconds:
    Long,

    val dailyOvertimeSeconds:
    Long,

    val dailyDoubleOvertimeSeconds:
    Long,

    /*
     * Break classification.
     */
    val baseSeconds:
    Long,

    val excludedSeconds:
    Long,

    /*
     * Weekly overlays.
     */
    val weeklyOvertimeRange:
    ShiftHoursCalculationSecondRange?,

    val weeklyDoubleOvertimeRange:
    ShiftHoursCalculationSecondRange?,

    /*
     * Seventh-Day overlays.
     */
    val seventhDayOvertimeRanges:
    List<ShiftHoursCalculationSecondRange>,

    val seventhDayDoubleOvertimeRanges:
    List<ShiftHoursCalculationSecondRange>,

    /*
     * Holiday overlays.
     *
     * More than one Holiday is preserved if the Contract configuration
     * happens to produce overlapping Holiday definitions.
     */
    val holidayOverlays:
    List<ShiftHoursCalculationHolidayOverlay>,

    val allowPyramidOvertime:
    Boolean,
) {

    val workSeconds:
            Long
        get() =
            Math.addExact(
                Math.addExact(
                    dailyRegularSeconds,
                    dailyOvertimeSeconds,
                ),
                dailyDoubleOvertimeSeconds,
            )

    val totalSegmentSeconds:
            Long
        get() =
            Math.addExact(
                Math.addExact(
                    workSeconds,
                    baseSeconds,
                ),
                excludedSeconds,
            )

    val hasHoliday:
            Boolean
        get() =
            holidayOverlays.isNotEmpty()

    /**
     * Holiday-attributed seconds.
     *
     * Note:
     * If two configured Holidays overlap the same seconds this value can
     * contain duplicated attribution. We intentionally preserve each
     * Holiday separately here.
     *
     * The final consolidation stage will resolve conflicting/overlapping
     * Holiday rate policies explicitly.
     */
    val holidayAttributedSeconds:
            Long
        get() =
            holidayOverlays.sumOf {
                it.durationSeconds
            }
}

data class ShiftHoursCalculationHolidayShiftClassification(
    val shiftId:
    UUID,

    /**
     * Keeps the authoritative UTC Shift/Holiday resolution available for
     * diagnostics and later financial processing.
     */
    val holidayResolution:
    ShiftHoursCalculationHolidayResolution,

    val segments:
    List<ShiftHoursCalculationHolidaySegment>,
) {

    val hasHoliday:
            Boolean
        get() =
            segments.any {
                it.hasHoliday
            }

    val holidayAttributedSeconds:
            Long
        get() =
            segments.sumOf {
                it.holidayAttributedSeconds
            }
}

data class ShiftHoursCalculationPayrollHolidayShiftResult(
    val shiftId:
    UUID,

    val seventhDayShift:
    ShiftHoursCalculationPayrollSeventhDayShiftResult,

    val holiday:
    ShiftHoursCalculationHolidayShiftClassification,
)

data class ShiftHoursCalculationBillingHolidayShiftResult(
    val shiftId:
    UUID,

    val seventhDayShift:
    ShiftHoursCalculationBillingSeventhDayShiftResult,

    val holiday:
    ShiftHoursCalculationHolidayShiftClassification,
)

data class ShiftHoursCalculationPayrollHolidayResult(
    val employeeId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val seventhDayQualification:
    ShiftHoursCalculationSeventhDayQualification,

    val shifts:
    List<ShiftHoursCalculationPayrollHolidayShiftResult>,
) {

    val shiftsWithHoliday:
            Int
        get() =
            shifts.count {
                it.holiday.hasHoliday
            }

    val holidayAttributedSeconds:
            Long
        get() =
            shifts.sumOf {
                it.holiday
                    .holidayAttributedSeconds
            }
}

data class ShiftHoursCalculationBillingHolidayResult(
    val employeeId:
    UUID,

    val clientId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val seventhDayQualification:
    ShiftHoursCalculationSeventhDayQualification,

    val shifts:
    List<ShiftHoursCalculationBillingHolidayShiftResult>,
) {

    val shiftsWithHoliday:
            Int
        get() =
            shifts.count {
                it.holiday.hasHoliday
            }

    val holidayAttributedSeconds:
            Long
        get() =
            shifts.sumOf {
                it.holiday
                    .holidayAttributedSeconds
            }
}