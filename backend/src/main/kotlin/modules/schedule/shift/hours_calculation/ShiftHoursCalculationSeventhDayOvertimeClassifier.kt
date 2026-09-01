package com.modules.schedule.shift.hours_calculation

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Applies Seventh-Day OT / Seventh-Day Double OT after Daily and Weekly OT.
 *
 * Internal duration unit: SECOND.
 *
 * GuardCommand defines the seventh day from the operational week:
 *
 * weekRangeStart.toLocalDate() + 6 days
 *
 * Seventh-Day overtime is eligible only when the Employee has eligible
 * WORK time on each of the seven calculation days of the operational week.
 *
 * Payroll:
 * - Employee + operational week.
 *
 * Billing:
 * - Employee + Client + operational week.
 *
 * Pyramiding:
 *
 * allowPyramidOvertime = true
 *     Seventh-Day premiums may overlap Daily and Weekly premiums.
 *
 * allowPyramidOvertime = false
 *     Seconds that already received Daily or Weekly OT premiums are removed
 *     from the Seventh-Day premium ranges.
 */
class ShiftHoursCalculationSeventhDayOvertimeClassifier {

    fun classifyPayroll(
        week:
        ShiftHoursCalculationPayrollWeeklyResult,
    ): ShiftHoursCalculationPayrollSeventhDayResult {

        val workedDays =
            week.shifts
                .flatMap { shift ->
                    if (
                        !shift.dailyShift.accumulatesOvertime
                    ) {
                        emptyList()
                    } else {
                        shift.weekly
                            .segments
                            .filter {
                                it.workSeconds > 0L
                            }
                            .map {
                                it.calculationDay
                            }
                    }
                }
                .toSet()

        val qualification =
            resolveQualification(
                weekRangeStart =
                    week.weekRangeStart,
                workedDays =
                    workedDays,
            )

        var seventhDayAccumulator =
            0L

        val results =
            mutableListOf<
                    ShiftHoursCalculationPayrollSeventhDayShiftResult
                    >()

        for (
        shift in
        week.shifts.sortedWith(
            compareBy<
                    ShiftHoursCalculationPayrollWeeklyShiftResult
                    > {
                it.dailyShift.interval.startLocal
            }.thenBy {
                it.dailyShift.interval.endLocal
            }.thenBy {
                it.shiftId.toString()
            }
        )
        ) {

            val classification =
                classifyShift(
                    shiftId =
                        shift.shiftId,

                    weekly =
                        shift.weekly,

                    rules =
                        shift.dailyShift
                            .input
                            .overtimeRules,

                    accumulatesOvertime =
                        shift.dailyShift
                            .accumulatesOvertime,

                    qualification =
                        qualification,

                    initialAccumulatorSeconds =
                        seventhDayAccumulator,
                )

            seventhDayAccumulator =
                classification
                    .finalAccumulatorSeconds

            results +=
                ShiftHoursCalculationPayrollSeventhDayShiftResult(
                    shiftId =
                        shift.shiftId,

                    weeklyShift =
                        shift,

                    seventhDay =
                        classification,
                )
        }

        return ShiftHoursCalculationPayrollSeventhDayResult(
            employeeId =
                week.employeeId,

            weekRangeStart =
                week.weekRangeStart,

            weekRangeEnd =
                week.weekRangeEnd,

            qualification =
                qualification,

            shifts =
                results,

            finalSeventhDayAccumulatorSeconds =
                seventhDayAccumulator,
        )
    }

    fun classifyBilling(
        week:
        ShiftHoursCalculationBillingWeeklyResult,
    ): ShiftHoursCalculationBillingSeventhDayResult {

        val workedDays =
            week.shifts
                .flatMap { shift ->
                    if (
                        !shift.dailyShift.overtimeEligible
                    ) {
                        emptyList()
                    } else {
                        shift.weekly
                            .segments
                            .filter {
                                it.workSeconds > 0L
                            }
                            .map {
                                it.calculationDay
                            }
                    }
                }
                .toSet()

        val qualification =
            resolveQualification(
                weekRangeStart =
                    week.weekRangeStart,
                workedDays =
                    workedDays,
            )

        var seventhDayAccumulator =
            0L

        val results =
            mutableListOf<
                    ShiftHoursCalculationBillingSeventhDayShiftResult
                    >()

        for (
        shift in
        week.shifts.sortedWith(
            compareBy<
                    ShiftHoursCalculationBillingWeeklyShiftResult
                    > {
                it.dailyShift.interval.startLocal
            }.thenBy {
                it.dailyShift.interval.endLocal
            }.thenBy {
                it.shiftId.toString()
            }
        )
        ) {

            val classification =
                classifyShift(
                    shiftId =
                        shift.shiftId,

                    weekly =
                        shift.weekly,

                    rules =
                        shift.dailyShift
                            .input
                            .overtimeRules,

                    accumulatesOvertime =
                        shift.dailyShift
                            .overtimeEligible,

                    qualification =
                        qualification,

                    initialAccumulatorSeconds =
                        seventhDayAccumulator,
                )

            seventhDayAccumulator =
                classification
                    .finalAccumulatorSeconds

            results +=
                ShiftHoursCalculationBillingSeventhDayShiftResult(
                    shiftId =
                        shift.shiftId,

                    weeklyShift =
                        shift,

                    seventhDay =
                        classification,
                )
        }

        return ShiftHoursCalculationBillingSeventhDayResult(
            employeeId =
                week.employeeId,

            clientId =
                week.clientId,

            weekRangeStart =
                week.weekRangeStart,

            weekRangeEnd =
                week.weekRangeEnd,

            qualification =
                qualification,

            shifts =
                results,

            finalSeventhDayAccumulatorSeconds =
                seventhDayAccumulator,
        )
    }

    /**
     * Applies the Seventh-Day stage to one unassigned Billing Shift.
     *
     * Seventh-Day OT is an Employee-based rule because qualification depends on
     * the Employee having eligible WORK on all seven calculation days.
     *
     * An unassigned Shift has no Employee, so it cannot qualify for Seventh-Day
     * OT and cannot participate in a Seventh-Day accumulator.
     *
     * The existing Daily and Weekly classifications are preserved unchanged.
     */
    fun classifyUnassignedBillingShift(
        shift:
        ShiftHoursCalculationBillingWeeklyShiftResult,
    ): ShiftHoursCalculationBillingSeventhDayShiftResult {

        require(
            shift.dailyShift.input.employeeId == null
        ) {
            "classifyUnassignedBillingShift requires an unassigned Shift."
        }

        require(
            !shift.dailyShift.overtimeEligible
        ) {
            "An unassigned Billing Shift cannot be Seventh-Day OT eligible."
        }

        /*
         * Build an explicit non-qualified Seventh-Day context.
         *
         * The dates are still derived from the Shift operational week so the
         * resulting metadata remains meaningful and deterministic.
         */
        val firstCalculationDay =
            shift.dailyShift
                .input
                .weekRangeStart
                .toLocalDate()

        val requiredDays =
            (0L..6L)
                .map {
                    firstCalculationDay.plusDays(it)
                }

        val qualification =
            ShiftHoursCalculationSeventhDayQualification(
                firstCalculationDay =
                    firstCalculationDay,

                seventhCalculationDay =
                    requiredDays.last(),

                requiredDays =
                    requiredDays,

                /*
                 * There is no Employee whose worked days can be accumulated.
                 */
                workedDays =
                    emptySet(),

                qualified =
                    false,
            )

        val classification =
            classifyShift(
                shiftId =
                    shift.shiftId,

                weekly =
                    shift.weekly,

                rules =
                    shift.dailyShift
                        .input
                        .overtimeRules,

                /*
                 * No Employee means no Seventh-Day accumulation or premium.
                 */
                accumulatesOvertime =
                    false,

                qualification =
                    qualification,

                initialAccumulatorSeconds =
                    0L,
            )

        /*
         * Defensive invariants.
         *
         * These protect the unassigned Billing path if the generic Seventh-Day
         * classifier changes in the future.
         */
        require(
            classification.finalAccumulatorSeconds == 0L
        ) {
            "Unassigned Billing Shift cannot advance the Seventh-Day OT accumulator."
        }

        require(
            classification.seventhDayOvertimeSeconds == 0L &&
                    classification.seventhDayDoubleOvertimeSeconds == 0L
        ) {
            "Unassigned Billing Shift cannot receive Seventh-Day OT."
        }

        return ShiftHoursCalculationBillingSeventhDayShiftResult(
            shiftId =
                shift.shiftId,

            weeklyShift =
                shift,

            seventhDay =
                classification,
        )
    }


    /**
     * Determines whether all seven operational calculation days contain
     * eligible WORK.
     */
    private fun resolveQualification(
        weekRangeStart:
        LocalDateTime,

        workedDays:
        Set<LocalDate>,
    ): ShiftHoursCalculationSeventhDayQualification {

        val firstDay =
            weekRangeStart
                .toLocalDate()

        val requiredDays =
            (0L..6L)
                .map {
                    firstDay.plusDays(it)
                }

        val seventhDay =
            requiredDays.last()

        return ShiftHoursCalculationSeventhDayQualification(
            firstCalculationDay =
                firstDay,

            seventhCalculationDay =
                seventhDay,

            requiredDays =
                requiredDays,

            workedDays =
                workedDays,

            qualified =
                requiredDays.all {
                    it in workedDays
                },
        )
    }

    private fun classifyShift(
        shiftId:
        UUID,

        weekly:
        ShiftHoursCalculationWeeklyShiftClassification,

        rules:
        ShiftHoursOvertimeRulesInput?,

        accumulatesOvertime:
        Boolean,

        qualification:
        ShiftHoursCalculationSeventhDayQualification,

        initialAccumulatorSeconds:
        Long,
    ): ShiftHoursCalculationSeventhDayShiftClassification {

        var accumulatorSeconds =
            initialAccumulatorSeconds

        val results =
            mutableListOf<
                    ShiftHoursCalculationSeventhDaySegment
                    >()

        for (
        segment in
        weekly.segments.sortedWith(
            compareBy<
                    ShiftHoursCalculationWeeklySegment
                    > {
                it.startLocal
            }.thenBy {
                it.endLocal
            }
        )
        ) {

            /*
             * Only WORK on the seventh calculation day can participate.
             */
            val eligibleSeventhDayWork =
                qualification.qualified &&
                        accumulatesOvertime &&
                        segment.calculationDay ==
                        qualification.seventhCalculationDay &&
                        segment.workSeconds > 0L

            if (
                !eligibleSeventhDayWork
            ) {

                results +=
                    segment.toSeventhDaySegment(
                        seventhDayOvertimeRanges =
                            emptyList(),

                        seventhDayDoubleOvertimeRanges =
                            emptyList(),

                        accumulatorBeforeSeconds =
                            accumulatorSeconds,

                        accumulatorAfterSeconds =
                            accumulatorSeconds,
                    )

                continue
            }

            val accumulatorBefore =
                accumulatorSeconds

            val accumulatorAfter =
                Math.addExact(
                    accumulatorBefore,
                    segment.workSeconds,
                )

            /*
             * WORK still advances the seventh-day accumulator even when the
             * jurisdiction does not define a Seventh-Day premium.
             */
            accumulatorSeconds =
                accumulatorAfter

            if (
                rules == null
            ) {

                results +=
                    segment.toSeventhDaySegment(
                        seventhDayOvertimeRanges =
                            emptyList(),

                        seventhDayDoubleOvertimeRanges =
                            emptyList(),

                        accumulatorBeforeSeconds =
                            accumulatorBefore,

                        accumulatorAfterSeconds =
                            accumulatorAfter,
                    )

                continue
            }

            val seventhOtThreshold =
                if (
                    rules.seventhDayOtActive
                ) {
                    ShiftHoursCalculationDurationUtils
                        .hoursToSeconds(
                            rules.seventhDayOtMinHours
                        )
                } else {
                    null
                }

            val seventhDoubleOtThreshold =
                if (
                    rules.seventhDayDoubleOtActive
                ) {
                    ShiftHoursCalculationDurationUtils
                        .hoursToSeconds(
                            rules.seventhDayDoubleOtMinHours
                        )
                } else {
                    null
                }

            validateThresholds(
                overtimeThreshold =
                    seventhOtThreshold,

                doubleOvertimeThreshold =
                    seventhDoubleOtThreshold,
            )

            val rawOvertimeRange =
                calculateRange(
                    accumulatorBeforeSeconds =
                        accumulatorBefore,

                    segmentSeconds =
                        segment.workSeconds,

                    rangeStartSeconds =
                        seventhOtThreshold,

                    rangeEndSeconds =
                        seventhDoubleOtThreshold,
                )

            val rawDoubleOvertimeRange =
                calculateRange(
                    accumulatorBeforeSeconds =
                        accumulatorBefore,

                    segmentSeconds =
                        segment.workSeconds,

                    rangeStartSeconds =
                        seventhDoubleOtThreshold,

                    rangeEndSeconds =
                        null,
                )

            val blockedRanges =
                if (
                    rules.allowPyramidOvertime
                ) {
                    emptyList()
                } else {
                    buildBlockedPremiumRanges(
                        segment
                    )
                }

            val seventhOvertimeRanges =
                subtractRanges(
                    source =
                        rawOvertimeRange,

                    blocked =
                        blockedRanges,
                )

            val seventhDoubleOvertimeRanges =
                subtractRanges(
                    source =
                        rawDoubleOvertimeRange,

                    blocked =
                        blockedRanges,
                )

            results +=
                segment.toSeventhDaySegment(
                    seventhDayOvertimeRanges =
                        seventhOvertimeRanges,

                    seventhDayDoubleOvertimeRanges =
                        seventhDoubleOvertimeRanges,

                    accumulatorBeforeSeconds =
                        accumulatorBefore,

                    accumulatorAfterSeconds =
                        accumulatorAfter,
                )
        }

        return ShiftHoursCalculationSeventhDayShiftClassification(
            shiftId =
                shiftId,

            initialAccumulatorSeconds =
                initialAccumulatorSeconds,

            finalAccumulatorSeconds =
                accumulatorSeconds,

            segments =
                results,
        )
    }

    /**
     * Daily OT ranges are deterministic because Daily classification is
     * chronological inside every WORK timeline segment:
     *
     * Regular
     * Daily OT
     * Daily Double OT
     */
    private fun buildBlockedPremiumRanges(
        segment:
        ShiftHoursCalculationWeeklySegment,
    ): List<ShiftHoursCalculationSecondRange> {

        val ranges =
            mutableListOf<
                    ShiftHoursCalculationSecondRange
                    >()

        var offset =
            segment.dailyRegularSeconds

        if (
            segment.dailyOvertimeSeconds > 0L
        ) {

            val end =
                Math.addExact(
                    offset,
                    segment.dailyOvertimeSeconds,
                )

            ranges +=
                ShiftHoursCalculationSecondRange(
                    startOffsetSeconds =
                        offset,

                    endOffsetSeconds =
                        end,
                )

            offset =
                end
        }

        if (
            segment.dailyDoubleOvertimeSeconds > 0L
        ) {

            val end =
                Math.addExact(
                    offset,
                    segment.dailyDoubleOvertimeSeconds,
                )

            ranges +=
                ShiftHoursCalculationSecondRange(
                    startOffsetSeconds =
                        offset,

                    endOffsetSeconds =
                        end,
                )
        }

        segment.weeklyOvertimeRange
            ?.let {
                ranges += it
            }

        segment.weeklyDoubleOvertimeRange
            ?.let {
                ranges += it
            }

        return mergeRanges(
            ranges
        )
    }

    /**
     * Calculates a premium range inside the current WORK segment.
     */
    private fun calculateRange(
        accumulatorBeforeSeconds:
        Long,

        segmentSeconds:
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

        val segmentGlobalStart =
            accumulatorBeforeSeconds

        val segmentGlobalEnd =
            Math.addExact(
                segmentGlobalStart,
                segmentSeconds,
            )

        val premiumGlobalEnd =
            rangeEndSeconds
                ?: Long.MAX_VALUE

        val overlapStart =
            maxOf(
                segmentGlobalStart,
                rangeStartSeconds,
            )

        val overlapEnd =
            minOf(
                segmentGlobalEnd,
                premiumGlobalEnd,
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
                        segmentGlobalStart,

            endOffsetSeconds =
                overlapEnd -
                        segmentGlobalStart,
        )
    }

    /**
     * Removes existing premium ranges from a Seventh-Day premium range.
     *
     * One source range may become multiple pieces after subtraction.
     */
    private fun subtractRanges(
        source:
        ShiftHoursCalculationSecondRange?,

        blocked:
        List<ShiftHoursCalculationSecondRange>,
    ): List<ShiftHoursCalculationSecondRange> {

        if (
            source == null
        ) {
            return emptyList()
        }

        var remaining =
            listOf(
                source
            )

        for (
        blockedRange in
        blocked
        ) {

            remaining =
                remaining.flatMap {
                    subtractRange(
                        source =
                            it,

                        blocked =
                            blockedRange,
                    )
                }

            if (
                remaining.isEmpty()
            ) {
                break
            }
        }

        return remaining
    }

    private fun subtractRange(
        source:
        ShiftHoursCalculationSecondRange,

        blocked:
        ShiftHoursCalculationSecondRange,
    ): List<ShiftHoursCalculationSecondRange> {

        val overlap =
            source.intersect(
                blocked
            )
                ?: return listOf(
                    source
                )

        val results =
            mutableListOf<
                    ShiftHoursCalculationSecondRange
                    >()

        if (
            source.startOffsetSeconds <
            overlap.startOffsetSeconds
        ) {
            results +=
                ShiftHoursCalculationSecondRange(
                    startOffsetSeconds =
                        source.startOffsetSeconds,

                    endOffsetSeconds =
                        overlap.startOffsetSeconds,
                )
        }

        if (
            overlap.endOffsetSeconds <
            source.endOffsetSeconds
        ) {
            results +=
                ShiftHoursCalculationSecondRange(
                    startOffsetSeconds =
                        overlap.endOffsetSeconds,

                    endOffsetSeconds =
                        source.endOffsetSeconds,
                )
        }

        return results
    }

    private fun mergeRanges(
        ranges:
        List<ShiftHoursCalculationSecondRange>,
    ): List<ShiftHoursCalculationSecondRange> {

        if (
            ranges.isEmpty()
        ) {
            return emptyList()
        }

        val ordered =
            ranges.sortedBy {
                it.startOffsetSeconds
            }

        val result =
            mutableListOf<
                    ShiftHoursCalculationSecondRange
                    >()

        var current =
            ordered.first()

        for (
        next in
        ordered.drop(1)
        ) {

            if (
                next.startOffsetSeconds <=
                current.endOffsetSeconds
            ) {

                current =
                    ShiftHoursCalculationSecondRange(
                        startOffsetSeconds =
                            current.startOffsetSeconds,

                        endOffsetSeconds =
                            maxOf(
                                current.endOffsetSeconds,
                                next.endOffsetSeconds,
                            ),
                    )
            } else {

                result +=
                    current

                current =
                    next
            }
        }

        result +=
            current

        return result
    }

    private fun validateThresholds(
        overtimeThreshold:
        Long?,

        doubleOvertimeThreshold:
        Long?,
    ) {

        if (
            overtimeThreshold != null &&
            doubleOvertimeThreshold != null
        ) {
            require(
                doubleOvertimeThreshold >=
                        overtimeThreshold
            ) {
                "Seventh-Day Double OT threshold cannot be lower than Seventh-Day OT threshold."
            }
        }
    }

    private fun ShiftHoursCalculationWeeklySegment
            .toSeventhDaySegment(
        seventhDayOvertimeRanges:
        List<ShiftHoursCalculationSecondRange>,

        seventhDayDoubleOvertimeRanges:
        List<ShiftHoursCalculationSecondRange>,

        accumulatorBeforeSeconds:
        Long,

        accumulatorAfterSeconds:
        Long,
    ): ShiftHoursCalculationSeventhDaySegment =
        ShiftHoursCalculationSeventhDaySegment(
            calculationDay =
                calculationDay,

            startLocal =
                startLocal,

            endLocal =
                endLocal,

            dailyRegularSeconds =
                dailyRegularSeconds,

            dailyOvertimeSeconds =
                dailyOvertimeSeconds,

            dailyDoubleOvertimeSeconds =
                dailyDoubleOvertimeSeconds,

            baseSeconds =
                baseSeconds,

            excludedSeconds =
                excludedSeconds,

            weeklyOvertimeRange =
                weeklyOvertimeRange,

            weeklyDoubleOvertimeRange =
                weeklyDoubleOvertimeRange,

            seventhDayOvertimeRanges =
                seventhDayOvertimeRanges,

            seventhDayDoubleOvertimeRanges =
                seventhDayDoubleOvertimeRanges,

            accumulatorBeforeSeconds =
                accumulatorBeforeSeconds,

            accumulatorAfterSeconds =
                accumulatorAfterSeconds,

            allowPyramidOvertime =
                allowPyramidOvertime,
        )
}

/**
 * Qualification metadata is explicit so later stages and tests can explain
 * why Seventh-Day OT did or did not apply.
 */
data class ShiftHoursCalculationSeventhDayQualification(
    val firstCalculationDay:
    LocalDate,

    val seventhCalculationDay:
    LocalDate,

    val requiredDays:
    List<LocalDate>,

    val workedDays:
    Set<LocalDate>,

    val qualified:
    Boolean,
)

data class ShiftHoursCalculationSeventhDaySegment(
    val calculationDay:
    LocalDate,

    val startLocal:
    LocalDateTime,

    val endLocal:
    LocalDateTime,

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

    val weeklyOvertimeRange:
    ShiftHoursCalculationSecondRange?,

    val weeklyDoubleOvertimeRange:
    ShiftHoursCalculationSecondRange?,

    val seventhDayOvertimeRanges:
    List<ShiftHoursCalculationSecondRange>,

    val seventhDayDoubleOvertimeRanges:
    List<ShiftHoursCalculationSecondRange>,

    val accumulatorBeforeSeconds:
    Long,

    val accumulatorAfterSeconds:
    Long,

    val allowPyramidOvertime:
    Boolean,
) {

    val workSeconds: Long
        get() =
            dailyRegularSeconds +
                    dailyOvertimeSeconds +
                    dailyDoubleOvertimeSeconds

    val seventhDayOvertimeSeconds: Long
        get() =
            seventhDayOvertimeRanges.sumOf {
                it.durationSeconds
            }

    val seventhDayDoubleOvertimeSeconds: Long
        get() =
            seventhDayDoubleOvertimeRanges.sumOf {
                it.durationSeconds
            }
}

data class ShiftHoursCalculationSeventhDayShiftClassification(
    val shiftId:
    UUID,

    val initialAccumulatorSeconds:
    Long,

    val finalAccumulatorSeconds:
    Long,

    val segments:
    List<
            ShiftHoursCalculationSeventhDaySegment
            >,
) {

    val seventhDayOvertimeSeconds: Long
        get() =
            segments.sumOf {
                it.seventhDayOvertimeSeconds
            }

    val seventhDayDoubleOvertimeSeconds: Long
        get() =
            segments.sumOf {
                it.seventhDayDoubleOvertimeSeconds
            }
}

data class ShiftHoursCalculationPayrollSeventhDayShiftResult(
    val shiftId:
    UUID,

    val weeklyShift:
    ShiftHoursCalculationPayrollWeeklyShiftResult,

    val seventhDay:
    ShiftHoursCalculationSeventhDayShiftClassification,
)

data class ShiftHoursCalculationBillingSeventhDayShiftResult(
    val shiftId:
    UUID,

    val weeklyShift:
    ShiftHoursCalculationBillingWeeklyShiftResult,

    val seventhDay:
    ShiftHoursCalculationSeventhDayShiftClassification,
)

data class ShiftHoursCalculationPayrollSeventhDayResult(
    val employeeId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val qualification:
    ShiftHoursCalculationSeventhDayQualification,

    val shifts:
    List<
            ShiftHoursCalculationPayrollSeventhDayShiftResult
            >,

    val finalSeventhDayAccumulatorSeconds:
    Long,
) {

    val seventhDayOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.seventhDay
                    .seventhDayOvertimeSeconds
            }

    val seventhDayDoubleOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.seventhDay
                    .seventhDayDoubleOvertimeSeconds
            }
}

data class ShiftHoursCalculationBillingSeventhDayResult(
    val employeeId:
    UUID,

    val clientId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val qualification:
    ShiftHoursCalculationSeventhDayQualification,

    val shifts:
    List<
            ShiftHoursCalculationBillingSeventhDayShiftResult
            >,

    val finalSeventhDayAccumulatorSeconds:
    Long,
) {

    val seventhDayOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.seventhDay
                    .seventhDayOvertimeSeconds
            }

    val seventhDayDoubleOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.seventhDay
                    .seventhDayDoubleOvertimeSeconds
            }
}

/**
 * Convenience property used while qualifying and classifying the
 * operational week's WORK segments.
 */
private val ShiftHoursCalculationWeeklySegment.workSeconds:
        Long
    get() =
        dailyRegularSeconds +
                dailyOvertimeSeconds +
                dailyDoubleOvertimeSeconds