package com.modules.schedule.shift.hours_calculation

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Applies Weekly OT / Weekly Double OT after Daily OT classification.
 *
 * Internal duration unit: SECOND.
 *
 * Weekly classifications are overlays over the Daily classification.
 *
 * Besides storing the number of Weekly OT seconds, this classifier also
 * preserves the exact segment-local range where the Weekly premium applies.
 *
 * This is required by later classifiers such as Seventh-Day OT because,
 * when pyramiding is disabled, they must know exactly which seconds already
 * received another overtime premium.
 */
class ShiftHoursCalculationWeeklyOvertimeClassifier {

    /**
     * Payroll Weekly OT accumulates across all Clients for the Employee.
     */
    fun classifyPayroll(
        week:
        ShiftHoursCalculationPayrollDailyWeekResult,
    ): ShiftHoursCalculationPayrollWeeklyResult {

        var accumulatorSeconds =
            0L

        val results =
            mutableListOf<
                    ShiftHoursCalculationPayrollWeeklyShiftResult
                    >()

        for (
        shift in
        week.shifts.sortedWith(
            compareBy<
                    ShiftHoursCalculationPayrollDailyShiftResult
                    > {
                it.interval.startLocal
            }.thenBy {
                it.interval.endLocal
            }.thenBy {
                it.shiftId.toString()
            }
        )
        ) {

            val classification =
                classifyShift(
                    shiftId =
                        shift.shiftId,

                    daily =
                        shift.daily,

                    rules =
                        shift.input.overtimeRules,

                    accumulatesOvertime =
                        shift.accumulatesOvertime,

                    initialAccumulatorSeconds =
                        accumulatorSeconds,
                )

            accumulatorSeconds =
                classification
                    .finalAccumulatorSeconds

            results +=
                ShiftHoursCalculationPayrollWeeklyShiftResult(
                    shiftId =
                        shift.shiftId,

                    dailyShift =
                        shift,

                    weekly =
                        classification,
                )
        }

        return ShiftHoursCalculationPayrollWeeklyResult(
            employeeId =
                week.employeeId,

            weekRangeStart =
                week.weekRangeStart,

            weekRangeEnd =
                week.weekRangeEnd,

            shifts =
                results,

            finalWeeklyAccumulatorSeconds =
                accumulatorSeconds,
        )
    }

    /**
     * Billing Weekly OT accumulates independently for each Employee +
     * Client workload.
     */
    fun classifyBilling(
        week:
        ShiftHoursCalculationBillingDailyWeekResult,
    ): ShiftHoursCalculationBillingWeeklyResult {

        var accumulatorSeconds =
            0L

        val results =
            mutableListOf<
                    ShiftHoursCalculationBillingWeeklyShiftResult
                    >()

        for (
        shift in
        week.shifts.sortedWith(
            compareBy<
                    ShiftHoursCalculationBillingDailyShiftResult
                    > {
                it.interval.startLocal
            }.thenBy {
                it.interval.endLocal
            }.thenBy {
                it.shiftId.toString()
            }
        )
        ) {

            val classification =
                classifyShift(
                    shiftId =
                        shift.shiftId,

                    daily =
                        shift.daily,

                    rules =
                        shift.input.overtimeRules,

                    accumulatesOvertime =
                        shift.overtimeEligible,

                    initialAccumulatorSeconds =
                        accumulatorSeconds,
                )

            accumulatorSeconds =
                classification
                    .finalAccumulatorSeconds

            results +=
                ShiftHoursCalculationBillingWeeklyShiftResult(
                    shiftId =
                        shift.shiftId,

                    dailyShift =
                        shift,

                    weekly =
                        classification,
                )
        }

        return ShiftHoursCalculationBillingWeeklyResult(
            employeeId =
                week.employeeId,

            clientId =
                week.clientId,

            weekRangeStart =
                week.weekRangeStart,

            weekRangeEnd =
                week.weekRangeEnd,

            shifts =
                results,

            finalWeeklyAccumulatorSeconds =
                accumulatorSeconds,
        )
    }

    /**
     * Applies the Weekly stage to one unassigned Billing Shift.
     *
     * An unassigned Shift has no Employee, therefore it cannot participate in
     * Employee-based Weekly OT accumulation.
     *
     * The Daily classification is preserved, while Weekly OT / Double OT
     * overlays remain empty and the Weekly accumulator remains at zero.
     */
    fun classifyUnassignedBillingShift(
        shift:
        ShiftHoursCalculationBillingDailyShiftResult,
    ): ShiftHoursCalculationBillingWeeklyShiftResult {

        require(
            shift.input.employeeId == null
        ) {
            "classifyUnassignedBillingShift requires an unassigned Shift."
        }

        require(
            !shift.overtimeEligible
        ) {
            "An unassigned Billing Shift cannot be Weekly OT eligible."
        }

        val classification =
            classifyShift(
                shiftId =
                    shift.shiftId,

                daily =
                    shift.daily,

                rules =
                    shift.input.overtimeRules,

                /*
                 * There is no Employee accumulator for an unassigned Shift.
                 */
                accumulatesOvertime =
                    false,

                initialAccumulatorSeconds =
                    0L,
            )

        /*
         * Defensive invariant:
         *
         * The generic classifier already preserves Daily classifications and
         * produces no Weekly premiums when accumulatesOvertime=false.
         *
         * Keep the invariant explicit here so future changes cannot accidentally
         * make an unassigned Shift participate in Weekly Billing OT.
         */
        require(
            classification.finalAccumulatorSeconds == 0L
        ) {
            "Unassigned Billing Shift cannot advance the Weekly OT accumulator."
        }

        require(
            classification.weeklyOvertimeSeconds == 0L &&
                    classification.weeklyDoubleOvertimeSeconds == 0L
        ) {
            "Unassigned Billing Shift cannot receive Weekly OT."
        }

        return ShiftHoursCalculationBillingWeeklyShiftResult(
            shiftId =
                shift.shiftId,

            dailyShift =
                shift,

            weekly =
                classification,
        )
    }

    private fun classifyShift(
        shiftId: UUID,

        daily:
        ShiftHoursCalculationDailyResult,

        rules:
        ShiftHoursOvertimeRulesInput?,

        accumulatesOvertime:
        Boolean,

        initialAccumulatorSeconds:
        Long,
    ): ShiftHoursCalculationWeeklyShiftClassification {

        require(
            initialAccumulatorSeconds >= 0L
        ) {
            "Weekly OT accumulator cannot be negative."
        }

        var accumulatorSeconds =
            initialAccumulatorSeconds

        val classifiedSegments =
            mutableListOf<
                    ShiftHoursCalculationWeeklySegment
                    >()

        for (
        segment in
        daily.segments.sortedWith(
            compareBy<
                    ShiftHoursCalculationDailySegment
                    > {
                it.startLocal
            }.thenBy {
                it.endLocal
            }
        )
        ) {

            val accumulatorBefore =
                accumulatorSeconds

            /*
             * BASE and EXCLUDED do not participate in Weekly OT.
             */
            if (
                segment.timelineType !=
                ShiftHoursCalculationTimelineSegmentType.WORK
            ) {

                classifiedSegments +=
                    createNoWeeklyOvertimeSegment(
                        segment =
                            segment,

                        accumulatorSeconds =
                            accumulatorBefore,
                    )

                continue
            }

            val workSeconds =
                Math.addExact(
                    Math.addExact(
                        segment.regularSeconds,
                        segment.overtimeSeconds,
                    ),
                    segment.doubleOvertimeSeconds,
                )

            require(
                workSeconds >= 0L
            ) {
                "Shift '$shiftId' contains invalid WORK seconds."
            }

            /*
             * Projected Payroll, billableOt=false Billing or missing
             * overtime rules do not move the Weekly OT accumulator.
             */
            if (
                !accumulatesOvertime ||
                rules == null
            ) {

                classifiedSegments +=
                    createNoWeeklyOvertimeSegment(
                        segment =
                            segment,

                        accumulatorSeconds =
                            accumulatorBefore,
                    )

                continue
            }

            val weeklyOtThreshold =
                if (
                    rules.weeklyOtActive
                ) {
                    ShiftHoursCalculationDurationUtils
                        .hoursToSeconds(
                            rules.weeklyOtMinHours
                        )
                } else {
                    null
                }

            val weeklyDoubleOtThreshold =
                if (
                    rules.weeklyDoubleOtActive
                ) {
                    ShiftHoursCalculationDurationUtils
                        .hoursToSeconds(
                            rules.weeklyDoubleOtMinHours
                        )
                } else {
                    null
                }

            validateThresholds(
                weeklyOtThreshold =
                    weeklyOtThreshold,

                weeklyDoubleOtThreshold =
                    weeklyDoubleOtThreshold,
            )

            val accumulatorAfter =
                Math.addExact(
                    accumulatorBefore,
                    workSeconds,
                )

            /*
             * Raw Weekly OT position before pyramid filtering.
             */
            val rawWeeklyOtRange =
                calculateWeeklyRange(
                    accumulatorBeforeSeconds =
                        accumulatorBefore,

                    segmentWorkSeconds =
                        workSeconds,

                    rangeStartSeconds =
                        weeklyOtThreshold,

                    rangeEndSeconds =
                        weeklyDoubleOtThreshold,
                )

            val rawWeeklyDoubleOtRange =
                calculateWeeklyRange(
                    accumulatorBeforeSeconds =
                        accumulatorBefore,

                    segmentWorkSeconds =
                        workSeconds,

                    rangeStartSeconds =
                        weeklyDoubleOtThreshold,

                    rangeEndSeconds =
                        null,
                )

            /*
             * Apply pyramiding policy.
             *
             * When pyramiding is disabled, Weekly premiums may only be
             * placed inside the Daily Regular portion:
             *
             * [0, dailyRegularSeconds)
             */
            val weeklyOtRange =
                eligibleWeeklyRange(
                    weeklyRange =
                        rawWeeklyOtRange,

                    dailyRegularSeconds =
                        segment.regularSeconds,

                    allowPyramidOvertime =
                        rules.allowPyramidOvertime,
                )

            val weeklyDoubleOtRange =
                eligibleWeeklyRange(
                    weeklyRange =
                        rawWeeklyDoubleOtRange,

                    dailyRegularSeconds =
                        segment.regularSeconds,

                    allowPyramidOvertime =
                        rules.allowPyramidOvertime,
                )

            accumulatorSeconds =
                accumulatorAfter

            classifiedSegments +=
                ShiftHoursCalculationWeeklySegment(
                    calculationDay =
                        segment.calculationDay,

                    startLocal =
                        segment.startLocal,

                    endLocal =
                        segment.endLocal,

                    dailyRegularSeconds =
                        segment.regularSeconds,

                    dailyOvertimeSeconds =
                        segment.overtimeSeconds,

                    dailyDoubleOvertimeSeconds =
                        segment.doubleOvertimeSeconds,

                    baseSeconds =
                        segment.baseSeconds,

                    excludedSeconds =
                        segment.excludedSeconds,

                    weeklyOvertimeRange =
                        weeklyOtRange,

                    weeklyDoubleOvertimeRange =
                        weeklyDoubleOtRange,

                    accumulatorBeforeSeconds =
                        accumulatorBefore,

                    accumulatorAfterSeconds =
                        accumulatorAfter,

                    allowPyramidOvertime =
                        rules.allowPyramidOvertime,
                )
        }

        return ShiftHoursCalculationWeeklyShiftClassification(
            shiftId =
                shiftId,

            initialAccumulatorSeconds =
                initialAccumulatorSeconds,

            finalAccumulatorSeconds =
                accumulatorSeconds,

            segments =
                classifiedSegments,
        )
    }

    /**
     * Converts one Weekly threshold into a segment-local range.
     *
     * Example:
     *
     * Weekly accumulator before = 38h
     * Current WORK segment       = 5h
     * Weekly OT threshold        = 40h
     *
     * Result:
     *
     * [2h, 5h)
     */
    private fun calculateWeeklyRange(
        accumulatorBeforeSeconds:
        Long,

        segmentWorkSeconds:
        Long,

        rangeStartSeconds:
        Long?,

        rangeEndSeconds:
        Long?,
    ): ShiftHoursCalculationSecondRange? {

        if (
            rangeStartSeconds == null
        ) {
            return null
        }

        val globalSegmentStart =
            accumulatorBeforeSeconds

        val globalSegmentEnd =
            Math.addExact(
                accumulatorBeforeSeconds,
                segmentWorkSeconds,
            )

        val globalRangeEnd =
            rangeEndSeconds
                ?: Long.MAX_VALUE

        val overlapStart =
            maxOf(
                globalSegmentStart,
                rangeStartSeconds,
            )

        val overlapEnd =
            minOf(
                globalSegmentEnd,
                globalRangeEnd,
            )

        if (
            overlapEnd <=
            overlapStart
        ) {
            return null
        }

        return ShiftHoursCalculationSecondRange(
            startOffsetSeconds =
                overlapStart -
                        globalSegmentStart,

            endOffsetSeconds =
                overlapEnd -
                        globalSegmentStart,
        )
    }

    /**
     * Applies the pyramid rule while preserving the exact resulting range.
     */
    private fun eligibleWeeklyRange(
        weeklyRange:
        ShiftHoursCalculationSecondRange?,

        dailyRegularSeconds:
        Long,

        allowPyramidOvertime:
        Boolean,
    ): ShiftHoursCalculationSecondRange? {

        if (
            weeklyRange == null
        ) {
            return null
        }

        if (
            allowPyramidOvertime
        ) {
            return weeklyRange
        }

        return weeklyRange
            .intersect(
                ShiftHoursCalculationSecondRange(
                    startOffsetSeconds =
                        0L,

                    endOffsetSeconds =
                        dailyRegularSeconds,
                )
            )
    }

    private fun validateThresholds(
        weeklyOtThreshold:
        Long?,

        weeklyDoubleOtThreshold:
        Long?,
    ) {

        if (
            weeklyOtThreshold != null &&
            weeklyDoubleOtThreshold != null
        ) {
            require(
                weeklyDoubleOtThreshold >=
                        weeklyOtThreshold
            ) {
                "Weekly Double OT threshold cannot be lower than Weekly OT threshold."
            }
        }
    }

    private fun createNoWeeklyOvertimeSegment(
        segment:
        ShiftHoursCalculationDailySegment,

        accumulatorSeconds:
        Long,
    ): ShiftHoursCalculationWeeklySegment =
        ShiftHoursCalculationWeeklySegment(
            calculationDay =
                segment.calculationDay,

            startLocal =
                segment.startLocal,

            endLocal =
                segment.endLocal,

            dailyRegularSeconds =
                segment.regularSeconds,

            dailyOvertimeSeconds =
                segment.overtimeSeconds,

            dailyDoubleOvertimeSeconds =
                segment.doubleOvertimeSeconds,

            baseSeconds =
                segment.baseSeconds,

            excludedSeconds =
                segment.excludedSeconds,

            weeklyOvertimeRange =
                null,

            weeklyDoubleOvertimeRange =
                null,

            accumulatorBeforeSeconds =
                accumulatorSeconds,

            accumulatorAfterSeconds =
                accumulatorSeconds,

            allowPyramidOvertime =
                false,
        )
}

/**
 * Segment-local half-open second range:
 *
 * [startOffsetSeconds, endOffsetSeconds)
 *
 * This model is shared by Weekly, Seventh-Day and later overtime layers.
 */
data class ShiftHoursCalculationSecondRange(
    val startOffsetSeconds:
    Long,

    val endOffsetSeconds:
    Long,
) {

    init {
        require(
            startOffsetSeconds >= 0L
        ) {
            "Range start cannot be negative."
        }

        require(
            endOffsetSeconds >=
                    startOffsetSeconds
        ) {
            "Range end cannot be lower than range start."
        }
    }

    val durationSeconds: Long
        get() =
            endOffsetSeconds -
                    startOffsetSeconds

    fun intersect(
        other:
        ShiftHoursCalculationSecondRange,
    ): ShiftHoursCalculationSecondRange? {

        val start =
            maxOf(
                startOffsetSeconds,
                other.startOffsetSeconds,
            )

        val end =
            minOf(
                endOffsetSeconds,
                other.endOffsetSeconds,
            )

        if (
            end <= start
        ) {
            return null
        }

        return ShiftHoursCalculationSecondRange(
            startOffsetSeconds =
                start,

            endOffsetSeconds =
                end,
        )
    }
}

data class ShiftHoursCalculationWeeklySegment(
    val calculationDay:
    LocalDate,

    val startLocal:
    LocalDateTime,

    val endLocal:
    LocalDateTime,

    /*
     * Daily classification.
     */
    val dailyRegularSeconds:
    Long,

    val dailyOvertimeSeconds:
    Long,

    val dailyDoubleOvertimeSeconds:
    Long,

    val baseSeconds:
    Long,

    val excludedSeconds:
    Long,

    /*
     * Exact Weekly premium overlays inside this WORK segment.
     */
    val weeklyOvertimeRange:
    ShiftHoursCalculationSecondRange?,

    val weeklyDoubleOvertimeRange:
    ShiftHoursCalculationSecondRange?,

    val accumulatorBeforeSeconds:
    Long,

    val accumulatorAfterSeconds:
    Long,

    val allowPyramidOvertime:
    Boolean,
) {

    val weeklyOvertimeSeconds: Long
        get() =
            weeklyOvertimeRange
                ?.durationSeconds
                ?: 0L

    val weeklyDoubleOvertimeSeconds: Long
        get() =
            weeklyDoubleOvertimeRange
                ?.durationSeconds
                ?: 0L
}

data class ShiftHoursCalculationWeeklyShiftClassification(
    val shiftId:
    UUID,

    val initialAccumulatorSeconds:
    Long,

    val finalAccumulatorSeconds:
    Long,

    val segments:
    List<
            ShiftHoursCalculationWeeklySegment
            >,
) {

    val weeklyOvertimeSeconds: Long
        get() =
            segments.sumOf {
                it.weeklyOvertimeSeconds
            }

    val weeklyDoubleOvertimeSeconds: Long
        get() =
            segments.sumOf {
                it.weeklyDoubleOvertimeSeconds
            }
}

data class ShiftHoursCalculationPayrollWeeklyShiftResult(
    val shiftId:
    UUID,

    val dailyShift:
    ShiftHoursCalculationPayrollDailyShiftResult,

    val weekly:
    ShiftHoursCalculationWeeklyShiftClassification,
)

data class ShiftHoursCalculationBillingWeeklyShiftResult(
    val shiftId:
    UUID,

    val dailyShift:
    ShiftHoursCalculationBillingDailyShiftResult,

    val weekly:
    ShiftHoursCalculationWeeklyShiftClassification,
)

data class ShiftHoursCalculationPayrollWeeklyResult(
    val employeeId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val shifts:
    List<
            ShiftHoursCalculationPayrollWeeklyShiftResult
            >,

    val finalWeeklyAccumulatorSeconds:
    Long,
) {

    val weeklyOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.weekly
                    .weeklyOvertimeSeconds
            }

    val weeklyDoubleOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.weekly
                    .weeklyDoubleOvertimeSeconds
            }
}

data class ShiftHoursCalculationBillingWeeklyResult(
    val employeeId:
    UUID,

    val clientId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val shifts:
    List<
            ShiftHoursCalculationBillingWeeklyShiftResult
            >,

    val finalWeeklyAccumulatorSeconds:
    Long,
) {

    val weeklyOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.weekly
                    .weeklyOvertimeSeconds
            }

    val weeklyDoubleOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.weekly
                    .weeklyDoubleOvertimeSeconds
            }
}