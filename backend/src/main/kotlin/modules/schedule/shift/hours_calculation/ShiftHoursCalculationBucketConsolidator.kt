package com.modules.schedule.shift.hours_calculation

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Consolidates all previously calculated classifications into final
 * second-based calculation buckets.
 *
 * Pipeline before this stage:
 *
 * Daily
 *      ↓
 * Weekly
 *      ↓
 * Seventh Day
 *      ↓
 * Holiday
 *      ↓
 * Bucket Consolidation
 *
 * This stage does NOT:
 *
 * - round time,
 * - calculate money,
 * - choose pay rates,
 * - choose billing rates,
 * - apply monetary multipliers.
 *
 * Its only responsibility is to produce an exact and explicit description
 * of how every financially relevant second is classified.
 */
class ShiftHoursCalculationBucketConsolidator {

    fun consolidatePayroll(
        result:
        ShiftHoursCalculationPayrollHolidayResult,
    ): ShiftHoursCalculationPayrollConsolidatedResult {

        val shifts =
            result.shifts.map {
                consolidatePayrollShift(
                    it
                )
            }

        return ShiftHoursCalculationPayrollConsolidatedResult(
            employeeId =
                result.employeeId,

            weekRangeStart =
                result.weekRangeStart,

            weekRangeEnd =
                result.weekRangeEnd,

            shifts =
                shifts,
        )
    }

    fun consolidateBilling(
        result:
        ShiftHoursCalculationBillingHolidayResult,
    ): ShiftHoursCalculationBillingConsolidatedResult {

        val shifts =
            result.shifts.map {
                consolidateBillingShift(
                    it
                )
            }

        return ShiftHoursCalculationBillingConsolidatedResult(
            employeeId =
                result.employeeId,

            clientId =
                result.clientId,

            weekRangeStart =
                result.weekRangeStart,

            weekRangeEnd =
                result.weekRangeEnd,

            shifts =
                shifts,
        )
    }

    private fun consolidatePayrollShift(
        shift:
        ShiftHoursCalculationPayrollHolidayShiftResult,
    ): ShiftHoursCalculationPayrollConsolidatedShiftResult {

        val segments =
            shift
                .holiday
                .segments
                .map {
                    consolidateSegment(
                        shiftId =
                            shift.shiftId,

                        segment =
                            it,
                    )
                }

        return ShiftHoursCalculationPayrollConsolidatedShiftResult(
            shiftId =
                shift.shiftId,

            input =
                shift
                    .seventhDayShift
                    .weeklyShift
                    .dailyShift
                    .input,

            worked =
                shift
                    .seventhDayShift
                    .weeklyShift
                    .dailyShift
                    .worked,

            accumulatesOvertime =
                shift
                    .seventhDayShift
                    .weeklyShift
                    .dailyShift
                    .accumulatesOvertime,

            segments =
                segments,
        )
    }

    private fun consolidateBillingShift(
        shift:
        ShiftHoursCalculationBillingHolidayShiftResult,
    ): ShiftHoursCalculationBillingConsolidatedShiftResult {

        val segments =
            shift
                .holiday
                .segments
                .map {
                    consolidateSegment(
                        shiftId =
                            shift.shiftId,

                        segment =
                            it,
                    )
                }

        return ShiftHoursCalculationBillingConsolidatedShiftResult(
            shiftId =
                shift.shiftId,

            input =
                shift
                    .seventhDayShift
                    .weeklyShift
                    .dailyShift
                    .input,

            worked =
                shift
                    .seventhDayShift
                    .weeklyShift
                    .dailyShift
                    .worked,

            overtimeEligible =
                shift
                    .seventhDayShift
                    .weeklyShift
                    .dailyShift
                    .overtimeEligible,

            segments =
                segments,
        )
    }

    /**
     * Consolidates one unassigned Billing Shift into atomic calculation buckets.
     *
     * An unassigned Shift does not belong to an Employee + Client overtime
     * workload, so it must not be wrapped in a normal Billing week result.
     *
     * At this stage Daily, Weekly, Seventh-Day and Holiday classifications have
     * already been resolved. Consolidation itself is Employee-independent.
     */
    fun consolidateUnassignedBillingShift(
        shift:
        ShiftHoursCalculationBillingHolidayShiftResult,
    ): ShiftHoursCalculationBillingConsolidatedShiftResult {

        val dailyShift =
            shift
                .seventhDayShift
                .weeklyShift
                .dailyShift

        require(
            dailyShift.input.employeeId == null
        ) {
            "consolidateUnassignedBillingShift requires an unassigned Shift."
        }

        require(
            !dailyShift.overtimeEligible
        ) {
            "An unassigned Billing Shift cannot be overtime eligible."
        }

        /*
         * Reuse the same segment consolidation used by assigned Billing Shifts.
         *
         * No financial rules are recalculated here. Daily, Weekly, Seventh-Day
         * and Holiday classifications have already been resolved upstream.
         */
        val segments =
            shift
                .holiday
                .segments
                .map { segment ->

                    consolidateSegment(
                        shiftId =
                            shift.shiftId,

                        segment =
                            segment,
                    )
                }

        return ShiftHoursCalculationBillingConsolidatedShiftResult(
            shiftId =
                shift.shiftId,

            input =
                dailyShift.input,

            worked =
                dailyShift.worked,

            /*
             * Unassigned Billing cannot participate in Employee-based OT.
             */
            overtimeEligible =
                false,

            segments =
                segments,
        )
    }

    /**
     * Converts one Holiday-stage segment into atomic pieces.
     *
     * Every boundary that can change classification becomes a split point.
     *
     * Example:
     *
     * 0 -------- 2h -------- 5h -------- 8h
     *             ^           ^
     *          Weekly OT    Holiday
     *
     * becomes:
     *
     * [0,2h)
     * [2h,5h)
     * [5h,8h)
     *
     * Each piece then receives its complete set of classifications.
     */
    private fun consolidateSegment(
        shiftId:
        UUID,

        segment:
        ShiftHoursCalculationHolidaySegment,
    ): ShiftHoursCalculationConsolidatedSegment {

        val segmentSeconds =
            segment.totalSegmentSeconds

        require(
            segmentSeconds > 0L
        ) {
            "Shift '$shiftId' contains an empty calculation segment."
        }

        val boundaries =
            buildBoundaries(
                segment =
                    segment,

                segmentSeconds =
                    segmentSeconds,
            )

        val pieces =
            boundaries
                .zipWithNext()
                .mapNotNull {
                        (
                            startOffset,
                            endOffset,
                        ) ->

                    if (
                        endOffset <=
                        startOffset
                    ) {
                        null
                    } else {
                        createPiece(
                            segment =
                                segment,

                            startOffsetSeconds =
                                startOffset,

                            endOffsetSeconds =
                                endOffset,
                        )
                    }
                }

        validatePieces(
            shiftId =
                shiftId,

            segmentSeconds =
                segmentSeconds,

            pieces =
                pieces,
        )

        return ShiftHoursCalculationConsolidatedSegment(
            calculationDay =
                segment.calculationDay,

            startLocal =
                segment.startLocal,

            endLocal =
                segment.endLocal,

            startUtc =
                segment.segmentStartUtc,

            endUtcExclusive =
                segment.segmentEndUtcExclusive,

            pieces =
                pieces,
        )
    }

    /**
     * Collects every point where classification can change.
     */
    private fun buildBoundaries(
        segment:
        ShiftHoursCalculationHolidaySegment,

        segmentSeconds:
        Long,
    ): List<Long> {

        val boundaries =
            mutableSetOf(
                0L,
                segmentSeconds,
            )

        /*
         * Daily classification is chronological:
         *
         * Regular
         * Daily OT
         * Daily Double OT
         *
         * BASE / EXCLUDED segments do not contain WORK classifications.
         */
        if (
            segment.workSeconds > 0L
        ) {

            val regularEnd =
                segment.dailyRegularSeconds

            val overtimeEnd =
                Math.addExact(
                    regularEnd,
                    segment.dailyOvertimeSeconds,
                )

            boundaries +=
                regularEnd

            boundaries +=
                overtimeEnd
        }

        addRangeBoundaries(
            boundaries =
                boundaries,

            range =
                segment.weeklyOvertimeRange,
        )

        addRangeBoundaries(
            boundaries =
                boundaries,

            range =
                segment.weeklyDoubleOvertimeRange,
        )

        segment
            .seventhDayOvertimeRanges
            .forEach {
                addRangeBoundaries(
                    boundaries,
                    it,
                )
            }

        segment
            .seventhDayDoubleOvertimeRanges
            .forEach {
                addRangeBoundaries(
                    boundaries,
                    it,
                )
            }

        segment
            .holidayOverlays
            .forEach {
                addRangeBoundaries(
                    boundaries,
                    it.range,
                )
            }

        return boundaries
            .filter {
                it >= 0L &&
                        it <= segmentSeconds
            }
            .sorted()
    }

    private fun addRangeBoundaries(
        boundaries:
        MutableSet<Long>,

        range:
        ShiftHoursCalculationSecondRange?,
    ) {

        if (
            range == null
        ) {
            return
        }

        boundaries +=
            range.startOffsetSeconds

        boundaries +=
            range.endOffsetSeconds
    }

    /**
     * Creates one atomic piece.
     *
     * Because every classification boundary has already been included in
     * buildBoundaries(), testing the beginning of the piece is enough to
     * determine whether the complete piece belongs to an overlay.
     */
    private fun createPiece(
        segment:
        ShiftHoursCalculationHolidaySegment,

        startOffsetSeconds:
        Long,

        endOffsetSeconds:
        Long,
    ): ShiftHoursCalculationConsolidatedPiece {

        val durationSeconds =
            endOffsetSeconds -
                    startOffsetSeconds

        val baseClassification =
            resolveBaseClassification(
                segment =
                    segment,

                startOffsetSeconds =
                    startOffsetSeconds,
            )

        val weeklyClassification =
            resolveWeeklyClassification(
                segment =
                    segment,

                startOffsetSeconds =
                    startOffsetSeconds,
            )

        val seventhDayClassification =
            resolveSeventhDayClassification(
                segment =
                    segment,

                startOffsetSeconds =
                    startOffsetSeconds,
            )

        val holidays =
            segment
                .holidayOverlays
                .filter {
                    it.range.contains(
                        startOffsetSeconds
                    )
                }
                .map {
                    ShiftHoursCalculationHolidayBucket(
                        holidayId =
                            it.holiday.holidayId,

                        name =
                            it.holiday.name,

                        date =
                            it.holiday.date,

                        rateType =
                            it.holiday.rateType,
                    )
                }

        return ShiftHoursCalculationConsolidatedPiece(
            startOffsetSeconds =
                startOffsetSeconds,

            endOffsetSeconds =
                endOffsetSeconds,

            durationSeconds =
                durationSeconds,

            startUtc =
                segment
                    .segmentStartUtc
                    .plusSeconds(
                        startOffsetSeconds
                    ),

            endUtcExclusive =
                segment
                    .segmentStartUtc
                    .plusSeconds(
                        endOffsetSeconds
                    ),

            baseClassification =
                baseClassification,

            weeklyClassification =
                weeklyClassification,

            seventhDayClassification =
                seventhDayClassification,

            holidays =
                holidays,

            allowPyramidOvertime =
                segment.allowPyramidOvertime,
        )
    }

    private fun resolveBaseClassification(
        segment:
        ShiftHoursCalculationHolidaySegment,

        startOffsetSeconds:
        Long,
    ): ShiftHoursCalculationBaseBucket {

        /*
         * A timeline segment is either WORK, BASE or EXCLUDED.
         */
        if (
            segment.baseSeconds > 0L
        ) {
            return ShiftHoursCalculationBaseBucket.BASE
        }

        if (
            segment.excludedSeconds > 0L
        ) {
            return ShiftHoursCalculationBaseBucket.EXCLUDED
        }

        val regularEnd =
            segment.dailyRegularSeconds

        val overtimeEnd =
            Math.addExact(
                regularEnd,
                segment.dailyOvertimeSeconds,
            )

        return when {

            startOffsetSeconds <
                    regularEnd ->
                ShiftHoursCalculationBaseBucket.REGULAR

            startOffsetSeconds <
                    overtimeEnd ->
                ShiftHoursCalculationBaseBucket.DAILY_OVERTIME

            else ->
                ShiftHoursCalculationBaseBucket.DAILY_DOUBLE_OVERTIME
        }
    }

    private fun resolveWeeklyClassification(
        segment:
        ShiftHoursCalculationHolidaySegment,

        startOffsetSeconds:
        Long,
    ): ShiftHoursCalculationWeeklyBucket {

        if (
            segment.weeklyDoubleOvertimeRange
                ?.contains(
                    startOffsetSeconds
                ) ==
            true
        ) {
            return ShiftHoursCalculationWeeklyBucket
                .WEEKLY_DOUBLE_OVERTIME
        }

        if (
            segment.weeklyOvertimeRange
                ?.contains(
                    startOffsetSeconds
                ) ==
            true
        ) {
            return ShiftHoursCalculationWeeklyBucket
                .WEEKLY_OVERTIME
        }

        return ShiftHoursCalculationWeeklyBucket.NONE
    }

    private fun resolveSeventhDayClassification(
        segment:
        ShiftHoursCalculationHolidaySegment,

        startOffsetSeconds:
        Long,
    ): ShiftHoursCalculationSeventhDayBucket {

        if (
            segment
                .seventhDayDoubleOvertimeRanges
                .any {
                    it.contains(
                        startOffsetSeconds
                    )
                }
        ) {
            return ShiftHoursCalculationSeventhDayBucket
                .SEVENTH_DAY_DOUBLE_OVERTIME
        }

        if (
            segment
                .seventhDayOvertimeRanges
                .any {
                    it.contains(
                        startOffsetSeconds
                    )
                }
        ) {
            return ShiftHoursCalculationSeventhDayBucket
                .SEVENTH_DAY_OVERTIME
        }

        return ShiftHoursCalculationSeventhDayBucket.NONE
    }

    private fun validatePieces(
        shiftId:
        UUID,

        segmentSeconds:
        Long,

        pieces:
        List<ShiftHoursCalculationConsolidatedPiece>,
    ) {

        val calculatedSeconds =
            pieces.sumOf {
                it.durationSeconds
            }

        require(
            calculatedSeconds ==
                    segmentSeconds
        ) {
            "Shift '$shiftId' bucket consolidation lost time. " +
                    "Expected=$segmentSeconds seconds, " +
                    "calculated=$calculatedSeconds seconds."
        }

        var expectedOffset =
            0L

        for (
        piece in
        pieces
        ) {

            require(
                piece.startOffsetSeconds ==
                        expectedOffset
            ) {
                "Shift '$shiftId' bucket consolidation contains a gap or overlap."
            }

            expectedOffset =
                piece.endOffsetSeconds
        }

        require(
            expectedOffset ==
                    segmentSeconds
        ) {
            "Shift '$shiftId' bucket consolidation does not cover the complete segment."
        }
    }
}

/**
 * Primary classification inherited from the Daily/Break timeline.
 *
 * Exactly one of these values applies to every atomic piece.
 */
enum class ShiftHoursCalculationBaseBucket {
    REGULAR,
    DAILY_OVERTIME,
    DAILY_DOUBLE_OVERTIME,
    BASE,
    EXCLUDED,
}

/**
 * Weekly premium overlay.
 */
enum class ShiftHoursCalculationWeeklyBucket {
    NONE,
    WEEKLY_OVERTIME,
    WEEKLY_DOUBLE_OVERTIME,
}

/**
 * Seventh-Day premium overlay.
 */
enum class ShiftHoursCalculationSeventhDayBucket {
    NONE,
    SEVENTH_DAY_OVERTIME,
    SEVENTH_DAY_DOUBLE_OVERTIME,
}

/**
 * Holiday attribution preserved independently from overtime.
 */
data class ShiftHoursCalculationHolidayBucket(
    val holidayId:
    UUID,

    val name:
    String,

    val date:
    LocalDate,

    val rateType:
    String,
)

/**
 * Smallest classification unit produced by the calculation engine.
 *
 * No classification changes inside this interval.
 */
data class ShiftHoursCalculationConsolidatedPiece(
    val startOffsetSeconds:
    Long,

    val endOffsetSeconds:
    Long,

    val durationSeconds:
    Long,

    val startUtc:
    Instant,

    val endUtcExclusive:
    Instant,

    val baseClassification:
    ShiftHoursCalculationBaseBucket,

    val weeklyClassification:
    ShiftHoursCalculationWeeklyBucket,

    val seventhDayClassification:
    ShiftHoursCalculationSeventhDayBucket,

    val holidays:
    List<ShiftHoursCalculationHolidayBucket>,

    val allowPyramidOvertime:
    Boolean,
) {

    val isHoliday:
            Boolean
        get() =
            holidays.isNotEmpty()

    val isExcluded:
            Boolean
        get() =
            baseClassification ==
                    ShiftHoursCalculationBaseBucket.EXCLUDED
}

data class ShiftHoursCalculationConsolidatedSegment(
    val calculationDay:
    LocalDate,

    val startLocal:
    LocalDateTime,

    val endLocal:
    LocalDateTime,

    val startUtc:
    Instant,

    val endUtcExclusive:
    Instant,

    val pieces:
    List<ShiftHoursCalculationConsolidatedPiece>,
) {

    val durationSeconds:
            Long
        get() =
            pieces.sumOf {
                it.durationSeconds
            }
}

data class ShiftHoursCalculationPayrollConsolidatedShiftResult(
    val shiftId:
    UUID,

    val input:
    ShiftHoursCalculationInput,

    val worked:
    Boolean,

    val accumulatesOvertime:
    Boolean,

    val segments:
    List<ShiftHoursCalculationConsolidatedSegment>,
)

data class ShiftHoursCalculationBillingConsolidatedShiftResult(
    val shiftId:
    UUID,

    val input:
    ShiftHoursCalculationInput,

    val worked:
    Boolean,

    val overtimeEligible:
    Boolean,

    val segments:
    List<ShiftHoursCalculationConsolidatedSegment>,
)

data class ShiftHoursCalculationPayrollConsolidatedResult(
    val employeeId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val shifts:
    List<ShiftHoursCalculationPayrollConsolidatedShiftResult>,
)

data class ShiftHoursCalculationBillingConsolidatedResult(
    val employeeId:
    UUID,

    val clientId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val shifts:
    List<ShiftHoursCalculationBillingConsolidatedShiftResult>,
)

/**
 * Half-open range membership helper.
 *
 * [startOffsetSeconds, endOffsetSeconds)
 */
private fun ShiftHoursCalculationSecondRange.contains(
    offsetSeconds:
    Long,
): Boolean =
    offsetSeconds >=
            startOffsetSeconds &&
            offsetSeconds <
            endOffsetSeconds