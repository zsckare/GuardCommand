package com.modules.schedule.shift.hours_calculation

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Builds the financial timeline consumed by the overtime engine.
 *
 * Internal calculation unit: SECOND.
 *
 * IMPORTANT:
 *
 * This processor does NOT independently decide where a calculation day
 * begins or ends.
 *
 * The ShiftHoursCalculationTimeSegmenter already determines the correct
 * calculationDay boundaries independently for Payroll and Billing.
 */
class ShiftHoursCalculationTimelineProcessor {

    /**
     * Builds a timeline from already segmented calculation-day intervals.
     *
     * Breaks are projected onto those segments while preserving the
     * calculationDay assigned by the TimeSegmenter.
     */
    fun build(
        timeSegments:
        List<ShiftHoursCalculationTimeSegment>,

        breakResult:
        ShiftHoursCalculationBreakResult,
    ): ShiftHoursCalculationTimeline {

        require(
            timeSegments.isNotEmpty()
        ) {
            "Shift Hours Calculation requires at least one time segment."
        }

        val orderedTimeSegments =
            timeSegments
                .sortedBy {
                    it.startLocal
                }

        validateTimeSegments(
            segments =
                orderedTimeSegments,
        )

        val financialSegments =
            mutableListOf<
                    ShiftHoursCalculationTimelineSegment
                    >()

        for (
        timeSegment in
        orderedTimeSegments
        ) {

            val breaksInSegment =
                breakResult
                    .positionedBreaks
                    .filter {
                        it.endLocal >
                                timeSegment.startLocal &&
                                it.startLocal <
                                timeSegment.endLocal
                    }
                    .sortedBy {
                        it.startLocal
                    }

            financialSegments +=
                buildCalculationDayTimeline(
                    timeSegment =
                        timeSegment,

                    positionedBreaks =
                        breaksInSegment,
                )
        }

        validateFinancialTimeline(
            timeSegments =
                orderedTimeSegments,

            timelineSegments =
                financialSegments,
        )

        return ShiftHoursCalculationTimeline(
            segments =
                financialSegments,

            unallocatedBreaks =
                breakResult
                    .unallocatedBreaks,
        )
    }

    private fun buildCalculationDayTimeline(
        timeSegment:
        ShiftHoursCalculationTimeSegment,

        positionedBreaks:
        List<ShiftHoursCalculationResolvedBreak>,
    ): List<ShiftHoursCalculationTimelineSegment> {

        val result =
            mutableListOf<
                    ShiftHoursCalculationTimelineSegment
                    >()

        var cursor =
            timeSegment.startLocal

        for (
        breakItem in
        positionedBreaks
        ) {

            val breakStart =
                maxOf(
                    breakItem.startLocal,
                    timeSegment.startLocal,
                )

            val breakEnd =
                minOf(
                    breakItem.endLocal,
                    timeSegment.endLocal,
                )

            if (
                breakEnd <=
                breakStart
            ) {
                continue
            }

            if (
                breakStart >
                cursor
            ) {
                result +=
                    createSegment(
                        calculationDay =
                            timeSegment
                                .calculationDay,

                        startLocal =
                            cursor,

                        endLocal =
                            breakStart,

                        type =
                            ShiftHoursCalculationTimelineSegmentType
                                .WORK,

                        source =
                            timeSegment.source,

                        status =
                            timeSegment.status,

                        breakId =
                            null,
                    )
            }

            result +=
                createSegment(
                    calculationDay =
                        timeSegment
                            .calculationDay,

                    startLocal =
                        breakStart,

                    endLocal =
                        breakEnd,

                    type =
                        breakItem
                            .treatment
                            .toTimelineSegmentType(),

                    source =
                        timeSegment.source,

                    status =
                        timeSegment.status,

                    breakId =
                        breakItem.breakId,
                )

            cursor =
                maxOf(
                    cursor,
                    breakEnd,
                )
        }

        if (
            cursor <
            timeSegment.endLocal
        ) {
            result +=
                createSegment(
                    calculationDay =
                        timeSegment
                            .calculationDay,

                    startLocal =
                        cursor,

                    endLocal =
                        timeSegment.endLocal,

                    type =
                        ShiftHoursCalculationTimelineSegmentType
                            .WORK,

                    source =
                        timeSegment.source,

                    status =
                        timeSegment.status,

                    breakId =
                        null,
                )
        }

        if (
            result.isEmpty()
        ) {
            result +=
                createSegment(
                    calculationDay =
                        timeSegment
                            .calculationDay,

                    startLocal =
                        timeSegment.startLocal,

                    endLocal =
                        timeSegment.endLocal,

                    type =
                        ShiftHoursCalculationTimelineSegmentType
                            .WORK,

                    source =
                        timeSegment.source,

                    status =
                        timeSegment.status,

                    breakId =
                        null,
                )
        }

        return result
    }

    private fun createSegment(
        calculationDay:
        LocalDate,

        startLocal:
        LocalDateTime,

        endLocal:
        LocalDateTime,

        type:
        ShiftHoursCalculationTimelineSegmentType,

        source:
        ShiftHoursCalculationTimeSource,

        status:
        ShiftHoursCalculationTimeStatus,

        breakId:
        UUID?,
    ): ShiftHoursCalculationTimelineSegment {

        require(
            endLocal >
                    startLocal
        ) {
            "Cannot create a zero or negative Shift Hours Calculation segment."
        }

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
            "Shift Hours Calculation generated a zero-length timeline segment."
        }

        return ShiftHoursCalculationTimelineSegment(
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

            type =
                type,

            source =
                source,

            status =
                status,

            breakId =
                breakId,
        )
    }

    /**
     * TimeSegmenter must return a continuous, non-overlapping sequence.
     */
    private fun validateTimeSegments(
        segments:
        List<ShiftHoursCalculationTimeSegment>,
    ) {

        for (
        index in
        1 until segments.size
        ) {

            val previous =
                segments[index - 1]

            val current =
                segments[index]

            require(
                previous.endLocal ==
                        current.startLocal
            ) {
                "Shift Hours Calculation time segments contain a gap or overlap."
            }
        }
    }

    /**
     * Financial classification must preserve every second from the
     * TimeSegmenter.
     */
    private fun validateFinancialTimeline(
        timeSegments:
        List<ShiftHoursCalculationTimeSegment>,

        timelineSegments:
        List<ShiftHoursCalculationTimelineSegment>,
    ) {

        val expectedSeconds =
            timeSegments.sumOf {
                it.durationSeconds
            }

        val actualSeconds =
            timelineSegments.sumOf {
                it.durationSeconds
            }

        require(
            expectedSeconds ==
                    actualSeconds
        ) {
            "Shift Hours Calculation timeline changed the total duration. " +
                    "Expected $expectedSeconds seconds but received " +
                    "$actualSeconds seconds."
        }
    }

    private fun ShiftHoursCalculationBreakTreatment
            .toTimelineSegmentType():
            ShiftHoursCalculationTimelineSegmentType =
        when (this) {

            ShiftHoursCalculationBreakTreatment.NONE ->
                ShiftHoursCalculationTimelineSegmentType
                    .EXCLUDED

            ShiftHoursCalculationBreakTreatment.BASE ->
                ShiftHoursCalculationTimelineSegmentType
                    .BASE

            ShiftHoursCalculationBreakTreatment.WORK ->
                ShiftHoursCalculationTimelineSegmentType
                    .WORK
        }
}

data class ShiftHoursCalculationTimeline(
    val segments:
    List<ShiftHoursCalculationTimelineSegment>,

    val unallocatedBreaks:
    List<ShiftHoursCalculationUnallocatedBreak>,
) {

    val workSeconds: Long
        get() =
            segments
                .filter {
                    it.type ==
                            ShiftHoursCalculationTimelineSegmentType
                                .WORK
                }
                .sumOf {
                    it.durationSeconds
                }

    val baseSeconds: Long
        get() =
            segments
                .filter {
                    it.type ==
                            ShiftHoursCalculationTimelineSegmentType
                                .BASE
                }
                .sumOf {
                    it.durationSeconds
                }

    val excludedSeconds: Long
        get() =
            segments
                .filter {
                    it.type ==
                            ShiftHoursCalculationTimelineSegmentType
                                .EXCLUDED
                }
                .sumOf {
                    it.durationSeconds
                }

    val totalSeconds: Long
        get() =
            segments.sumOf {
                it.durationSeconds
            }

    val includedSeconds: Long
        get() =
            workSeconds +
                    baseSeconds
}

data class ShiftHoursCalculationTimelineSegment(
    /**
     * Calculation-day key determined by TimeSegmenter.
     *
     * Daily OT and Seventh-Day logic must use this value.
     */
    val calculationDay:
    LocalDate,

    val calendarStartDate:
    LocalDate,

    val calendarEndDate:
    LocalDate,

    val startLocal:
    LocalDateTime,

    val endLocal:
    LocalDateTime,

    val durationSeconds:
    Long,

    val type:
    ShiftHoursCalculationTimelineSegmentType,

    val source:
    ShiftHoursCalculationTimeSource,

    val status:
    ShiftHoursCalculationTimeStatus,

    val breakId:
    UUID?,
) {

    val isOvertimeClassifiable: Boolean
        get() =
            type ==
                    ShiftHoursCalculationTimelineSegmentType
                        .WORK

    val isIncluded: Boolean
        get() =
            type !=
                    ShiftHoursCalculationTimelineSegmentType
                        .EXCLUDED
}

enum class ShiftHoursCalculationTimelineSegmentType {
    WORK,
    BASE,
    EXCLUDED,
}