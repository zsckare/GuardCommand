package com.modules.schedule.shift.hours_calculation

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Splits effective Payroll and Billing intervals into calculation-day
 * segments.
 *
 * Internal duration unit: SECOND.
 *
 * Daily splitting is controlled independently by:
 *
 * - CompanyScheduleSettings.payrollSplitDay
 * - CompanyScheduleSettings.billingSplitDay
 *
 * When splitting is enabled, the boundary is local midnight in the
 * Location timezone. Because TimeResolver already converts authoritative
 * UTC clocks into Location-local LocalDateTime values, this produces the
 * correct midnight boundary for the calculation date without storing a
 * fixed UTC midnight that could become incorrect across DST changes.
 *
 * When splitting is disabled, the complete interval remains one
 * calculation day even when it crosses calendar midnight.
 */
class ShiftHoursCalculationTimeSegmenter {

    fun splitPayroll(
        shift: ShiftHoursCalculationPayrollShift,
        interval: ShiftHoursCalculationTimeInterval,
    ): List<ShiftHoursCalculationTimeSegment> =
        split(
            shiftId =
                shift.input.shiftId,
            interval =
                interval,
            splitDay =
                shift.input.payrollSplitDay,
        )

    fun splitBilling(
        shift: ShiftHoursCalculationBillingShift,
        interval: ShiftHoursCalculationTimeInterval,
    ): List<ShiftHoursCalculationTimeSegment> =
        split(
            shiftId =
                shift.input.shiftId,
            interval =
                interval,
            splitDay =
                shift.input.billingSplitDay,
        )

    private fun split(
        shiftId: java.util.UUID,
        interval: ShiftHoursCalculationTimeInterval,
        splitDay: Boolean,
    ): List<ShiftHoursCalculationTimeSegment> {

        require(
            interval.endLocal >
                    interval.startLocal
        ) {
            "Shift '$shiftId' has an invalid calculation interval."
        }

        /*
         * No daily splitting:
         *
         * Preserve the complete interval as one calculation day.
         * Its calculation-day key is anchored to the interval start.
         */
        if (
            !splitDay
        ) {
            return listOf(
                createSegment(
                    calculationDay =
                        interval
                            .startLocal
                            .toLocalDate(),
                    startLocal =
                        interval.startLocal,
                    endLocal =
                        interval.endLocal,
                    source =
                        interval.source,
                    status =
                        interval.status,
                )
            )
        }

        /*
         * Daily splitting enabled:
         *
         * Split at each Location-local midnight.
         */
        val segments =
            mutableListOf<
                    ShiftHoursCalculationTimeSegment
                    >()

        var segmentStart =
            interval.startLocal

        while (
            segmentStart <
            interval.endLocal
        ) {
            val calculationDay =
                segmentStart
                    .toLocalDate()

            val nextMidnight =
                calculationDay
                    .plusDays(1)
                    .atStartOfDay()

            val segmentEnd =
                minOf(
                    interval.endLocal,
                    nextMidnight,
                )

            segments +=
                createSegment(
                    calculationDay =
                        calculationDay,
                    startLocal =
                        segmentStart,
                    endLocal =
                        segmentEnd,
                    source =
                        interval.source,
                    status =
                        interval.status,
                )

            segmentStart =
                segmentEnd
        }

        validatePreservedDuration(
            shiftId =
                shiftId,
            interval =
                interval,
            segments =
                segments,
        )

        return segments
    }

    private fun createSegment(
        calculationDay: LocalDate,
        startLocal: LocalDateTime,
        endLocal: LocalDateTime,
        source: ShiftHoursCalculationTimeSource,
        status: ShiftHoursCalculationTimeStatus,
    ): ShiftHoursCalculationTimeSegment {

        val durationSeconds =
            Duration
                .between(
                    startLocal,
                    endLocal,
                )
                .seconds

        require(
            durationSeconds >
                    0L
        ) {
            "Shift Hours Calculation generated a zero or negative segment."
        }

        return ShiftHoursCalculationTimeSegment(
            calculationDay =
                calculationDay,
            calendarStartDate =
                startLocal
                    .toLocalDate(),
            calendarEndDate =
                endLocal
                    .toLocalDate(),
            startLocal =
                startLocal,
            endLocal =
                endLocal,
            durationSeconds =
                durationSeconds,
            source =
                source,
            status =
                status,
        )
    }

    private fun validatePreservedDuration(
        shiftId: java.util.UUID,
        interval: ShiftHoursCalculationTimeInterval,
        segments: List<ShiftHoursCalculationTimeSegment>,
    ) {

        val originalSeconds =
            Duration
                .between(
                    interval.startLocal,
                    interval.endLocal,
                )
                .seconds

        val segmentedSeconds =
            segments.sumOf {
                it.durationSeconds
            }

        require(
            originalSeconds ==
                    segmentedSeconds
        ) {
            "Shift '$shiftId' segmentation changed the total duration. " +
                    "Expected $originalSeconds seconds but received " +
                    "$segmentedSeconds seconds."
        }
    }
}

/**
 * One calculation-day portion of an effective Payroll/Billing interval.
 *
 * calculationDay is the key that Daily OT and Seventh-Day processing
 * should use. Do not infer the calculation day again downstream.
 */
data class ShiftHoursCalculationTimeSegment(
    val calculationDay: LocalDate,

    /**
     * Physical calendar date where this segment starts.
     */
    val calendarStartDate: LocalDate,

    /**
     * Physical calendar date where this segment ends.
     *
     * A segment ending exactly at midnight naturally has the following
     * calendar date here.
     */
    val calendarEndDate: LocalDate,

    val startLocal: LocalDateTime,
    val endLocal: LocalDateTime,

    /**
     * Exact internal duration. Never truncate to minutes during
     * classification.
     */
    val durationSeconds: Long,

    val source: ShiftHoursCalculationTimeSource,
    val status: ShiftHoursCalculationTimeStatus,
) {
    val isActual: Boolean
        get() =
            status ==
                    ShiftHoursCalculationTimeStatus
                        .ACTUAL

    val isProjected: Boolean
        get() =
            status ==
                    ShiftHoursCalculationTimeStatus
                        .PROJECTED
}
