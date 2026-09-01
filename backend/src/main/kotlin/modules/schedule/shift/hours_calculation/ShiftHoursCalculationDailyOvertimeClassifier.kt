package com.modules.schedule.shift.hours_calculation

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Applies Daily Regular / Overtime / Double Overtime classification.
 *
 * Internal duration unit: SECOND.
 *
 * IMPORTANT:
 *
 * This classifier can receive an accumulator produced by previously
 * processed Shifts.
 *
 * That is required because Daily OT belongs to an Employee calculation
 * day, not to an individual Shift.
 *
 * Example:
 *
 * Shift A: 08:00 - 14:00 = 6h
 * Shift B: 16:00 - 21:00 = 5h
 *
 * Daily OT threshold = 8h
 *
 * Result:
 *
 * Shift A -> 6h Regular
 * Shift B -> 2h Regular + 3h OT
 */
class ShiftHoursCalculationDailyOvertimeClassifier {

    /**
     * Payroll classification.
     *
     * accumulatesOvertime=false is used for projected/unworked Payroll
     * Shifts. Those Shifts are still classified financially, but they do
     * not affect the actual Payroll Daily OT accumulator.
     */
    fun classifyPayroll(
        timeline: ShiftHoursCalculationTimeline,
        rules: ShiftHoursOvertimeRulesInput?,
        accumulatesOvertime: Boolean,
        initialAccumulator:
        ShiftHoursCalculationDailyAccumulator =
            ShiftHoursCalculationDailyAccumulator(),
    ): ShiftHoursCalculationDailyResult =
        classify(
            timeline = timeline,
            rules = rules,
            overtimeEnabled =
                accumulatesOvertime,
            initialAccumulator =
                initialAccumulator,
        )

    /**
     * Billing classification.
     *
     * overtimeEligible normally reflects Shift.billableOt.
     *
     * Billing accumulation is maintained independently from Payroll.
     */
    fun classifyBilling(
        timeline: ShiftHoursCalculationTimeline,
        rules: ShiftHoursOvertimeRulesInput?,
        overtimeEligible: Boolean,
        initialAccumulator:
        ShiftHoursCalculationDailyAccumulator =
            ShiftHoursCalculationDailyAccumulator(),
    ): ShiftHoursCalculationDailyResult =
        classify(
            timeline = timeline,
            rules = rules,
            overtimeEnabled =
                overtimeEligible,
            initialAccumulator =
                initialAccumulator,
        )

    private fun classify(
        timeline: ShiftHoursCalculationTimeline,
        rules: ShiftHoursOvertimeRulesInput?,
        overtimeEnabled: Boolean,
        initialAccumulator:
        ShiftHoursCalculationDailyAccumulator,
    ): ShiftHoursCalculationDailyResult {

        /*
         * Work on a mutable copy.
         *
         * The caller's accumulator remains immutable and can safely be
         * retained for auditing/debugging.
         */
        val dailyAccumulators =
            initialAccumulator
                .workSecondsByDay
                .toMutableMap()

        val classifiedSegments =
            mutableListOf<
                    ShiftHoursCalculationDailySegment
                    >()

        /*
         * Timeline segments must be processed chronologically so Daily
         * accumulation behaves correctly across the Shift.
         */
        for (
        segment in
        timeline
            .segments
            .sortedBy {
                it.startLocal
            }
        ) {

            val accumulatorBefore =
                dailyAccumulators[
                    segment.calculationDay
                ] ?: 0L

            when (
                segment.type
            ) {

                /*
                 * NONE Break treatment.
                 *
                 * Completely excluded from the financial calculation and
                 * from the OT accumulator.
                 */
                ShiftHoursCalculationTimelineSegmentType
                    .EXCLUDED -> {

                    classifiedSegments +=
                        segment.toDailySegment(
                            regularSeconds = 0L,
                            overtimeSeconds = 0L,
                            doubleOvertimeSeconds = 0L,
                            baseSeconds = 0L,
                            excludedSeconds =
                                segment.durationSeconds,
                            overtimeAccumulatorBeforeSeconds =
                                accumulatorBefore,
                            overtimeAccumulatorAfterSeconds =
                                accumulatorBefore,
                        )
                }

                /*
                 * BASE Break treatment.
                 *
                 * Included financially as base time, but intentionally does
                 * not consume Daily OT thresholds.
                 */
                ShiftHoursCalculationTimelineSegmentType
                    .BASE -> {

                    classifiedSegments +=
                        segment.toDailySegment(
                            regularSeconds = 0L,
                            overtimeSeconds = 0L,
                            doubleOvertimeSeconds = 0L,
                            baseSeconds =
                                segment.durationSeconds,
                            excludedSeconds = 0L,
                            overtimeAccumulatorBeforeSeconds =
                                accumulatorBefore,
                            overtimeAccumulatorAfterSeconds =
                                accumulatorBefore,
                        )
                }

                /*
                 * Normal work.
                 */
                ShiftHoursCalculationTimelineSegmentType
                    .WORK -> {

                    /*
                     * No OT classification applies.
                     *
                     * This includes projected/unworked Payroll time and
                     * Billing Shifts where billableOt=false.
                     *
                     * The seconds are still financially Regular, but the
                     * actual OT accumulator does not move.
                     */
                    if (
                        !overtimeEnabled ||
                        rules == null
                    ) {
                        classifiedSegments +=
                            segment.toDailySegment(
                                regularSeconds =
                                    segment.durationSeconds,
                                overtimeSeconds = 0L,
                                doubleOvertimeSeconds = 0L,
                                baseSeconds = 0L,
                                excludedSeconds = 0L,
                                overtimeAccumulatorBeforeSeconds =
                                    accumulatorBefore,
                                overtimeAccumulatorAfterSeconds =
                                    accumulatorBefore,
                            )

                        continue
                    }

                    val classification =
                        classifyWorkSeconds(
                            durationSeconds =
                                segment.durationSeconds,
                            accumulatorBeforeSeconds =
                                accumulatorBefore,
                            rules =
                                rules,
                        )

                    val accumulatorAfter =
                        Math.addExact(
                            accumulatorBefore,
                            segment.durationSeconds,
                        )

                    dailyAccumulators[
                        segment.calculationDay
                    ] =
                        accumulatorAfter

                    classifiedSegments +=
                        segment.toDailySegment(
                            regularSeconds =
                                classification
                                    .regularSeconds,
                            overtimeSeconds =
                                classification
                                    .overtimeSeconds,
                            doubleOvertimeSeconds =
                                classification
                                    .doubleOvertimeSeconds,
                            baseSeconds = 0L,
                            excludedSeconds = 0L,
                            overtimeAccumulatorBeforeSeconds =
                                accumulatorBefore,
                            overtimeAccumulatorAfterSeconds =
                                accumulatorAfter,
                        )
                }
            }
        }

        val finalAccumulator =
            ShiftHoursCalculationDailyAccumulator(
                workSecondsByDay =
                    dailyAccumulators
                        .toMap(),
            )

        return ShiftHoursCalculationDailyResult(
            segments =
                classifiedSegments,
            days =
                buildDaySummaries(
                    classifiedSegments
                ),
            initialAccumulator =
                initialAccumulator,
            finalAccumulator =
                finalAccumulator,
        )
    }

    /**
     * Classifies one WORK interval against the amount of WORK already
     * accumulated in its calculation day.
     */
    private fun classifyWorkSeconds(
        durationSeconds: Long,
        accumulatorBeforeSeconds: Long,
        rules: ShiftHoursOvertimeRulesInput,
    ): ClassifiedWorkSeconds {

        require(
            durationSeconds >= 0L
        ) {
            "WORK duration cannot be negative."
        }

        require(
            accumulatorBeforeSeconds >= 0L
        ) {
            "Daily OT accumulator cannot be negative."
        }

        val overtimeThreshold =
            if (
                rules.dailyOtActive
            ) {
                ShiftHoursCalculationDurationUtils
                    .hoursToSeconds(
                        rules.dailyOtMinHours
                    )
            } else {
                null
            }

        val doubleOvertimeThreshold =
            if (
                rules.dailyDoubleOtActive
            ) {
                ShiftHoursCalculationDurationUtils
                    .hoursToSeconds(
                        rules.dailyDoubleOtMinHours
                    )
            } else {
                null
            }

        validateThresholds(
            overtimeThreshold =
                overtimeThreshold,
            doubleOvertimeThreshold =
                doubleOvertimeThreshold,
        )

        val segmentStart =
            accumulatorBeforeSeconds

        val segmentEnd =
            Math.addExact(
                accumulatorBeforeSeconds,
                durationSeconds,
            )

        var regularSeconds =
            durationSeconds

        var overtimeSeconds =
            0L

        var doubleOvertimeSeconds =
            0L

        if (
            overtimeThreshold != null
        ) {

            regularSeconds =
                overlapSeconds(
                    start =
                        segmentStart,
                    end =
                        segmentEnd,
                    rangeStart = 0L,
                    rangeEnd =
                        overtimeThreshold,
                )

            /*
             * When Double OT is configured, normal OT occupies the range
             * between the Daily OT and Daily Double OT thresholds.
             */
            overtimeSeconds =
                overlapSeconds(
                    start =
                        segmentStart,
                    end =
                        segmentEnd,
                    rangeStart =
                        overtimeThreshold,
                    rangeEnd =
                        doubleOvertimeThreshold
                            ?: Long.MAX_VALUE,
                )

            if (
                doubleOvertimeThreshold != null
            ) {
                doubleOvertimeSeconds =
                    overlapSeconds(
                        start =
                            segmentStart,
                        end =
                            segmentEnd,
                        rangeStart =
                            doubleOvertimeThreshold,
                        rangeEnd =
                            Long.MAX_VALUE,
                    )
            }
        } else if (
            doubleOvertimeThreshold != null
        ) {

            /*
             * GuardCommand does not assume Daily OT must be active simply
             * because Daily Double OT is active.
             */
            regularSeconds =
                overlapSeconds(
                    start =
                        segmentStart,
                    end =
                        segmentEnd,
                    rangeStart = 0L,
                    rangeEnd =
                        doubleOvertimeThreshold,
                )

            doubleOvertimeSeconds =
                overlapSeconds(
                    start =
                        segmentStart,
                    end =
                        segmentEnd,
                    rangeStart =
                        doubleOvertimeThreshold,
                    rangeEnd =
                        Long.MAX_VALUE,
                )
        }

        require(
            regularSeconds +
                    overtimeSeconds +
                    doubleOvertimeSeconds ==
                    durationSeconds
        ) {
            "Daily OT classification changed the WORK duration."
        }

        return ClassifiedWorkSeconds(
            regularSeconds =
                regularSeconds,
            overtimeSeconds =
                overtimeSeconds,
            doubleOvertimeSeconds =
                doubleOvertimeSeconds,
        )
    }

    /**
     * A malformed configuration such as:
     *
     * OT       = 12 hours
     * DoubleOT = 8 hours
     *
     * would make the classification ranges ambiguous.
     */
    private fun validateThresholds(
        overtimeThreshold: Long?,
        doubleOvertimeThreshold: Long?,
    ) {

        if (
            overtimeThreshold != null &&
            doubleOvertimeThreshold != null
        ) {
            require(
                doubleOvertimeThreshold >=
                        overtimeThreshold
            ) {
                "Daily Double OT threshold cannot be lower than Daily OT threshold."
            }
        }
    }

    /**
     * Returns the intersection between:
     *
     * [start, end)
     *
     * and
     *
     * [rangeStart, rangeEnd)
     */
    private fun overlapSeconds(
        start: Long,
        end: Long,
        rangeStart: Long,
        rangeEnd: Long,
    ): Long {

        val overlapStart =
            maxOf(
                start,
                rangeStart,
            )

        val overlapEnd =
            minOf(
                end,
                rangeEnd,
            )

        return maxOf(
            0L,
            overlapEnd -
                    overlapStart,
        )
    }

    private fun buildDaySummaries(
        segments:
        List<ShiftHoursCalculationDailySegment>,
    ): List<ShiftHoursCalculationDailySummary> =
        segments
            .groupBy {
                it.calculationDay
            }
            .toSortedMap()
            .map {
                    (
                        calculationDay,
                        daySegments,
                    ) ->

                ShiftHoursCalculationDailySummary(
                    calculationDay =
                        calculationDay,

                    regularSeconds =
                        daySegments.sumOf {
                            it.regularSeconds
                        },

                    overtimeSeconds =
                        daySegments.sumOf {
                            it.overtimeSeconds
                        },

                    doubleOvertimeSeconds =
                        daySegments.sumOf {
                            it.doubleOvertimeSeconds
                        },

                    baseSeconds =
                        daySegments.sumOf {
                            it.baseSeconds
                        },

                    excludedSeconds =
                        daySegments.sumOf {
                            it.excludedSeconds
                        },

                    overtimeAccumulatorSeconds =
                        daySegments.maxOfOrNull {
                            it.overtimeAccumulatorAfterSeconds
                        } ?: 0L,
                )
            }

    private fun ShiftHoursCalculationTimelineSegment
            .toDailySegment(
        regularSeconds: Long,
        overtimeSeconds: Long,
        doubleOvertimeSeconds: Long,
        baseSeconds: Long,
        excludedSeconds: Long,
        overtimeAccumulatorBeforeSeconds: Long,
        overtimeAccumulatorAfterSeconds: Long,
    ): ShiftHoursCalculationDailySegment =
        ShiftHoursCalculationDailySegment(
            calculationDay =
                calculationDay,

            startLocal =
                startLocal,

            endLocal =
                endLocal,

            timelineType =
                type,

            regularSeconds =
                regularSeconds,

            overtimeSeconds =
                overtimeSeconds,

            doubleOvertimeSeconds =
                doubleOvertimeSeconds,

            baseSeconds =
                baseSeconds,

            excludedSeconds =
                excludedSeconds,

            overtimeAccumulatorBeforeSeconds =
                overtimeAccumulatorBeforeSeconds,

            overtimeAccumulatorAfterSeconds =
                overtimeAccumulatorAfterSeconds,
        )

    private data class ClassifiedWorkSeconds(
        val regularSeconds: Long,
        val overtimeSeconds: Long,
        val doubleOvertimeSeconds: Long,
    )
}

/**
 * Daily WORK accumulation carried between Shifts.
 *
 * Key = calculationDay.
 *
 * Value = WORK seconds already consumed for Daily OT purposes.
 */
data class ShiftHoursCalculationDailyAccumulator(
    val workSecondsByDay:
    Map<LocalDate, Long> =
        emptyMap(),
) {

    fun secondsFor(
        calculationDay: LocalDate,
    ): Long =
        workSecondsByDay[
            calculationDay
        ] ?: 0L
}

data class ShiftHoursCalculationDailyResult(
    val segments:
    List<ShiftHoursCalculationDailySegment>,

    val days:
    List<ShiftHoursCalculationDailySummary>,

    val initialAccumulator:
    ShiftHoursCalculationDailyAccumulator,

    val finalAccumulator:
    ShiftHoursCalculationDailyAccumulator,
) {

    val regularSeconds: Long
        get() =
            segments.sumOf {
                it.regularSeconds
            }

    val overtimeSeconds: Long
        get() =
            segments.sumOf {
                it.overtimeSeconds
            }

    val doubleOvertimeSeconds: Long
        get() =
            segments.sumOf {
                it.doubleOvertimeSeconds
            }

    val baseSeconds: Long
        get() =
            segments.sumOf {
                it.baseSeconds
            }

    val excludedSeconds: Long
        get() =
            segments.sumOf {
                it.excludedSeconds
            }

    val includedSeconds: Long
        get() =
            regularSeconds +
                    overtimeSeconds +
                    doubleOvertimeSeconds +
                    baseSeconds
}

data class ShiftHoursCalculationDailySegment(
    val calculationDay: LocalDate,

    val startLocal: LocalDateTime,
    val endLocal: LocalDateTime,

    val timelineType:
    ShiftHoursCalculationTimelineSegmentType,

    val regularSeconds: Long,
    val overtimeSeconds: Long,
    val doubleOvertimeSeconds: Long,

    val baseSeconds: Long,
    val excludedSeconds: Long,

    val overtimeAccumulatorBeforeSeconds:
    Long,

    val overtimeAccumulatorAfterSeconds:
    Long,
)

data class ShiftHoursCalculationDailySummary(
    val calculationDay: LocalDate,

    val regularSeconds: Long,
    val overtimeSeconds: Long,
    val doubleOvertimeSeconds: Long,

    val baseSeconds: Long,
    val excludedSeconds: Long,

    val overtimeAccumulatorSeconds: Long,
)