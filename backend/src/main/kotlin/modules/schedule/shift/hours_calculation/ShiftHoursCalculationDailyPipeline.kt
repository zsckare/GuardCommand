package com.modules.schedule.shift.hours_calculation

import java.time.LocalDateTime
import java.util.UUID

/**
 * Orchestrates the calculation pipeline through Daily OT.
 *
 * This class does not decide which Shifts must be recalculated.
 * ShiftHoursCalculationService is responsible for preparing the affected
 * Payroll and Billing workloads.
 *
 * Pipeline:
 *
 * TimeResolver
 *      ↓
 * TimeSegmenter
 *      ↓
 * BreakProcessor
 *      ↓
 * TimelineProcessor
 *      ↓
 * DailyOvertimeClassifier
 */
class ShiftHoursCalculationDailyPipeline(
    private val timeResolver:
    ShiftHoursCalculationTimeResolver =
        ShiftHoursCalculationTimeResolver(),

    private val timeSegmenter:
    ShiftHoursCalculationTimeSegmenter =
        ShiftHoursCalculationTimeSegmenter(),

    private val breakProcessor:
    ShiftHoursCalculationBreakProcessor =
        ShiftHoursCalculationBreakProcessor(),

    private val timelineProcessor:
    ShiftHoursCalculationTimelineProcessor =
        ShiftHoursCalculationTimelineProcessor(),

    private val dailyOvertimeClassifier:
    ShiftHoursCalculationDailyOvertimeClassifier =
        ShiftHoursCalculationDailyOvertimeClassifier(),
) {

    /**
     * Calculates one Payroll Employee Week.
     *
     * Payroll Daily OT accumulation is shared across all Clients for the
     * Employee within the operational week.
     */
    fun calculatePayrollWeek(
        workload:
        ShiftHoursCalculationPayrollEmployeeWeek,
    ): ShiftHoursCalculationPayrollDailyWeekResult {

        var accumulator =
            ShiftHoursCalculationDailyAccumulator()

        val results =
            mutableListOf<
                    ShiftHoursCalculationPayrollDailyShiftResult
                    >()

        /*
         * Resolve the effective Payroll interval before sorting.
         *
         * Payroll clocks may differ from scheduled time after Attendance
         * or Timekeeping corrections.
         */
        val preparedShifts =
            workload
                .shifts
                .map { shift ->

                    val interval =
                        timeResolver
                            .resolvePayroll(
                                shift
                            )

                    PreparedPayrollShift(
                        shift =
                            shift,

                        interval =
                            interval,
                    )
                }
                .sortedWith(
                    compareBy<
                            PreparedPayrollShift
                            > {
                        it.interval
                            .startLocal
                    }.thenBy {
                        it.interval
                            .endLocal
                    }.thenBy {
                        it.shift
                            .input
                            .shiftId
                            .toString()
                    }
                )

        for (
        preparedShift in
        preparedShifts
        ) {

            val shift =
                preparedShift.shift

            val interval =
                preparedShift.interval

            /*
             * Determine Payroll calculation-day boundaries.
             */
            val timeSegments =
                timeSegmenter
                    .splitPayroll(
                        shift =
                            shift,

                        interval =
                            interval,
                    )

            /*
             * Resolve Break positions and Payroll treatments.
             */
            val breakResult =
                breakProcessor
                    .processPayroll(
                        shift =
                            shift,

                        interval =
                            interval,
                    )

            /*
             * Convert WORK / BASE / EXCLUDED intervals into the financial
             * timeline consumed by overtime classification.
             */
            val timeline =
                timelineProcessor
                    .build(
                        timeSegments =
                            timeSegments,

                        breakResult =
                            breakResult,
                    )

            /*
             * Daily OT accumulation survives between Shifts.
             */
            val dailyResult =
                dailyOvertimeClassifier
                    .classifyPayroll(
                        timeline =
                            timeline,

                        rules =
                            shift
                                .input
                                .overtimeRules,

                        accumulatesOvertime =
                            shift
                                .accumulatesOvertime,

                        initialAccumulator =
                            accumulator,
                    )

            accumulator =
                dailyResult
                    .finalAccumulator

            results +=
                ShiftHoursCalculationPayrollDailyShiftResult(
                    shiftId =
                        shift
                            .input
                            .shiftId,

                    input =
                        shift.input,

                    worked =
                        shift.worked,

                    accumulatesOvertime =
                        shift
                            .accumulatesOvertime,

                    interval =
                        interval,

                    timeSegments =
                        timeSegments,

                    breakResult =
                        breakResult,

                    timeline =
                        timeline,

                    daily =
                        dailyResult,
                )
        }

        return ShiftHoursCalculationPayrollDailyWeekResult(
            employeeId =
                workload.employeeId,

            weekRangeStart =
                workload.weekRangeStart,

            weekRangeEnd =
                workload.weekRangeEnd,

            shifts =
                results,

            finalDailyAccumulator =
                accumulator,
        )
    }

    /**
     * Calculates one Billing Employee + Client Week.
     *
     * Billing OT accumulation is intentionally isolated per Client.
     */
    fun calculateBillingWeek(
        workload:
        ShiftHoursCalculationBillingEmployeeClientWeek,
    ): ShiftHoursCalculationBillingDailyWeekResult {

        var accumulator =
            ShiftHoursCalculationDailyAccumulator()

        val results =
            mutableListOf<
                    ShiftHoursCalculationBillingDailyShiftResult
                    >()

        val preparedShifts =
            workload
                .shifts
                .map { shift ->

                    val interval =
                        timeResolver
                            .resolveBilling(
                                shift
                            )

                    PreparedBillingShift(
                        shift =
                            shift,

                        interval =
                            interval,
                    )
                }
                .sortedWith(
                    compareBy<
                            PreparedBillingShift
                            > {
                        it.interval
                            .startLocal
                    }.thenBy {
                        it.interval
                            .endLocal
                    }.thenBy {
                        it.shift
                            .input
                            .shiftId
                            .toString()
                    }
                )

        for (
        preparedShift in
        preparedShifts
        ) {

            val shift =
                preparedShift.shift

            val interval =
                preparedShift.interval

            val timeSegments =
                timeSegmenter
                    .splitBilling(
                        shift =
                            shift,

                        interval =
                            interval,
                    )

            val breakResult =
                breakProcessor
                    .processBilling(
                        shift =
                            shift,

                        interval =
                            interval,
                    )

            val timeline =
                timelineProcessor
                    .build(
                        timeSegments =
                            timeSegments,

                        breakResult =
                            breakResult,
                    )

            val dailyResult =
                dailyOvertimeClassifier
                    .classifyBilling(
                        timeline =
                            timeline,

                        rules =
                            shift
                                .input
                                .overtimeRules,

                        overtimeEligible =
                            shift
                                .overtimeEligible,

                        initialAccumulator =
                            accumulator,
                    )

            accumulator =
                dailyResult
                    .finalAccumulator

            results +=
                ShiftHoursCalculationBillingDailyShiftResult(
                    shiftId =
                        shift
                            .input
                            .shiftId,

                    input =
                        shift.input,

                    worked =
                        shift.worked,

                    overtimeEligible =
                        shift
                            .overtimeEligible,

                    interval =
                        interval,

                    timeSegments =
                        timeSegments,

                    breakResult =
                        breakResult,

                    timeline =
                        timeline,

                    daily =
                        dailyResult,
                )
        }

        return ShiftHoursCalculationBillingDailyWeekResult(
            employeeId =
                workload.employeeId,

            clientId =
                workload.clientId,

            weekRangeStart =
                workload.weekRangeStart,

            weekRangeEnd =
                workload.weekRangeEnd,

            shifts =
                results,

            finalDailyAccumulator =
                accumulator,
        )
    }

    /**
     * Calculates Billing for an unassigned Shift.
     *
     * Without an Employee there is no Employee OT accumulator, but the
     * Shift can still produce projected Billing hours.
     */
    fun calculateUnassignedBillingShift(
        shift:
        ShiftHoursCalculationBillingShift,
    ): ShiftHoursCalculationBillingDailyShiftResult {

        require(
            shift.input.employeeId ==
                    null
        ) {
            "calculateUnassignedBillingShift requires an unassigned Shift."
        }

        val interval =
            timeResolver
                .resolveBilling(
                    shift
                )

        val timeSegments =
            timeSegmenter
                .splitBilling(
                    shift =
                        shift,

                    interval =
                        interval,
                )

        val breakResult =
            breakProcessor
                .processBilling(
                    shift =
                        shift,

                    interval =
                        interval,
                )

        val timeline =
            timelineProcessor
                .build(
                    timeSegments =
                        timeSegments,

                    breakResult =
                        breakResult,
                )

        /*
         * An unassigned Shift cannot accumulate Employee Billing OT.
         */
        val dailyResult =
            dailyOvertimeClassifier
                .classifyBilling(
                    timeline =
                        timeline,

                    rules =
                        shift
                            .input
                            .overtimeRules,

                    overtimeEligible =
                        false,
                )

        return ShiftHoursCalculationBillingDailyShiftResult(
            shiftId =
                shift
                    .input
                    .shiftId,

            input =
                shift.input,

            worked =
                shift.worked,

            overtimeEligible =
                false,

            interval =
                interval,

            timeSegments =
                timeSegments,

            breakResult =
                breakResult,

            timeline =
                timeline,

            daily =
                dailyResult,
        )
    }

    private data class PreparedPayrollShift(
        val shift:
        ShiftHoursCalculationPayrollShift,

        val interval:
        ShiftHoursCalculationTimeInterval,
    )

    private data class PreparedBillingShift(
        val shift:
        ShiftHoursCalculationBillingShift,

        val interval:
        ShiftHoursCalculationTimeInterval,
    )
}

/**
 * Daily-calculated Payroll result for one Employee operational week.
 */
data class ShiftHoursCalculationPayrollDailyWeekResult(
    val employeeId: UUID,

    val weekRangeStart: LocalDateTime,
    val weekRangeEnd: LocalDateTime,

    val shifts:
    List<
            ShiftHoursCalculationPayrollDailyShiftResult
            >,

    val finalDailyAccumulator:
    ShiftHoursCalculationDailyAccumulator,
) {

    val regularSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .regularSeconds
            }

    val overtimeSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .overtimeSeconds
            }

    val doubleOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .doubleOvertimeSeconds
            }

    val baseSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .baseSeconds
            }

    val excludedSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .excludedSeconds
            }
}

/**
 * Daily-calculated Billing result for one Employee + Client operational
 * week.
 */
data class ShiftHoursCalculationBillingDailyWeekResult(
    val employeeId: UUID,
    val clientId: UUID,

    val weekRangeStart: LocalDateTime,
    val weekRangeEnd: LocalDateTime,

    val shifts:
    List<
            ShiftHoursCalculationBillingDailyShiftResult
            >,

    val finalDailyAccumulator:
    ShiftHoursCalculationDailyAccumulator,
) {

    val regularSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .regularSeconds
            }

    val overtimeSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .overtimeSeconds
            }

    val doubleOvertimeSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .doubleOvertimeSeconds
            }

    val baseSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .baseSeconds
            }

    val excludedSeconds: Long
        get() =
            shifts.sumOf {
                it.daily
                    .excludedSeconds
            }
}

/**
 * Complete Daily-stage Payroll result for one Shift.
 */
data class ShiftHoursCalculationPayrollDailyShiftResult(
    val shiftId: UUID,

    val input:
    ShiftHoursCalculationInput,

    val worked:
    Boolean,

    val accumulatesOvertime:
    Boolean,

    val interval:
    ShiftHoursCalculationTimeInterval,

    val timeSegments:
    List<
            ShiftHoursCalculationTimeSegment
            >,

    val breakResult:
    ShiftHoursCalculationBreakResult,

    val timeline:
    ShiftHoursCalculationTimeline,

    val daily:
    ShiftHoursCalculationDailyResult,
)

/**
 * Complete Daily-stage Billing result for one Shift.
 */
data class ShiftHoursCalculationBillingDailyShiftResult(
    val shiftId: UUID,

    val input:
    ShiftHoursCalculationInput,

    val worked:
    Boolean,

    val overtimeEligible:
    Boolean,

    val interval:
    ShiftHoursCalculationTimeInterval,

    val timeSegments:
    List<
            ShiftHoursCalculationTimeSegment
            >,

    val breakResult:
    ShiftHoursCalculationBreakResult,

    val timeline:
    ShiftHoursCalculationTimeline,

    val daily:
    ShiftHoursCalculationDailyResult,
)