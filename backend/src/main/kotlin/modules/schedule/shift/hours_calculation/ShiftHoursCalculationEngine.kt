package com.modules.schedule.shift.hours_calculation

import java.util.UUID

/**
 * Main orchestration entry point for Shift Hours Calculation.
 *
 * This class coordinates the complete calculation pipeline.
 *
 * It does not contain calculation rules itself. Each calculation concern
 * remains delegated to its specialized component.
 *
 * Pipeline:
 *
 * Raw database inputs
 *      ↓
 * Workload preparation
 *      ↓
 * Daily OT
 *      ↓
 * Weekly OT
 *      ↓
 * Seventh-Day OT
 *      ↓
 * Holiday
 *      ↓
 * Bucket consolidation
 *      ↓
 * Duration rounding
 *      ↓
 * Monetary calculation
 */
class ShiftHoursCalculationEngine(
    private val calculationService:
    ShiftHoursCalculationService,

    private val dailyPipeline:
    ShiftHoursCalculationDailyPipeline =
        ShiftHoursCalculationDailyPipeline(),

    private val weeklyOvertimeClassifier:
    ShiftHoursCalculationWeeklyOvertimeClassifier =
        ShiftHoursCalculationWeeklyOvertimeClassifier(),

    private val seventhDayOvertimeClassifier:
    ShiftHoursCalculationSeventhDayOvertimeClassifier =
        ShiftHoursCalculationSeventhDayOvertimeClassifier(),

    private val holidayClassifier:
    ShiftHoursCalculationHolidayClassifier =
        ShiftHoursCalculationHolidayClassifier(),

    private val bucketConsolidator:
    ShiftHoursCalculationBucketConsolidator =
        ShiftHoursCalculationBucketConsolidator(),

    private val roundingProcessor:
    ShiftHoursCalculationRoundingProcessor =
        ShiftHoursCalculationRoundingProcessor(),

    private val monetaryCalculator:
    ShiftHoursCalculationMonetaryCalculator =
        ShiftHoursCalculationMonetaryCalculator(),
) {

    /**
     * Executes every currently supported Shift Hours Calculation stage.
     *
     * previousEmployeeId and currentEmployeeId are important when a Shift is
     * reassigned because the operational-week totals of both Employees may
     * need to be recalculated.
     *
     * Payroll and Billing rounding policies are intentionally independent.
     */
    suspend fun calculate(
        companyId:
        UUID,

        shiftId:
        UUID,

        previousEmployeeId:
        UUID? = null,

        currentEmployeeId:
        UUID? = null,

        payrollRoundingRule:
        ShiftHoursCalculationRoundingRule =
            ShiftHoursCalculationRoundingRule.none(),

        billingRoundingRule:
        ShiftHoursCalculationRoundingRule =
            ShiftHoursCalculationRoundingRule.none(),
    ): ShiftHoursCalculationEngineResult {

        /*
         * Retrieve raw calculation inputs and build the correct accumulation
         * scopes.
         *
         * Payroll:
         * Employee + operational week.
         *
         * Billing:
         * Employee + Client + operational week.
         */
        val batch =
            calculationService
                .prepareCalculation(
                    companyId =
                        companyId,

                    shiftId =
                        shiftId,

                    previousEmployeeId =
                        previousEmployeeId,

                    currentEmployeeId =
                        currentEmployeeId,
                )

        /*
         * Payroll calculation.
         *
         * Every Employee week is independent.
         */
        val payrollResults =
            batch
                .payrollEmployeeWeeks
                .map { workload ->

                    calculatePayrollWeek(
                        workload =
                            workload,

                        roundingRule =
                            payrollRoundingRule,
                    )
                }

        /*
         * Assigned Billing calculation.
         *
         * Every Employee + Client + operational week is independent.
         */
        val billingResults =
            batch
                .billingEmployeeClientWeeks
                .map { workload ->

                    calculateBillingWeek(
                        workload =
                            workload,

                        roundingRule =
                            billingRoundingRule,
                    )
                }

        /*
         * Unassigned Billing Shifts are intentionally kept separate.
         *
         * Without an Employee there is no Employee-based Billing OT
         * accumulator, so they cannot be forced into the normal
         * Employee + Client weekly pipeline.
         *
         * The Daily stage can still calculate their projected hours.
         *
         * We will connect their post-Daily financial result in the next
         * isolated step.
         */
        val unassignedBillingDailyResults =
            batch
                .unassignedBillingShifts
                .map { shift ->

                    dailyPipeline
                        .calculateUnassignedBillingShift(
                            shift
                        )
                }

        return ShiftHoursCalculationEngineResult(
            companyId =
                batch.companyId,

            targetShiftId =
                batch.targetShiftId,

            targetShift =
                batch.targetShift,

            payroll =
                payrollResults,

            billing =
                billingResults,

            unassignedBillingDaily =
                unassignedBillingDailyResults,
        )
    }

    /**
     * Runs the complete Payroll pipeline for one Employee operational week.
     */
    private fun calculatePayrollWeek(
        workload:
        ShiftHoursCalculationPayrollEmployeeWeek,

        roundingRule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationPayrollMonetaryResult {

        val daily =
            dailyPipeline
                .calculatePayrollWeek(
                    workload
                )

        val weekly =
            weeklyOvertimeClassifier
                .classifyPayroll(
                    daily
                )

        val seventhDay =
            seventhDayOvertimeClassifier
                .classifyPayroll(
                    weekly
                )

        val holiday =
            holidayClassifier
                .classifyPayroll(
                    seventhDay
                )

        val consolidated =
            bucketConsolidator
                .consolidatePayroll(
                    holiday
                )

        val rounded =
            roundingProcessor
                .roundPayroll(
                    result =
                        consolidated,

                    rule =
                        roundingRule,
                )

        return monetaryCalculator
            .calculatePayroll(
                rounded
            )
    }

    /**
     * Runs the complete Billing pipeline for one Employee + Client
     * operational week.
     */
    private fun calculateBillingWeek(
        workload:
        ShiftHoursCalculationBillingEmployeeClientWeek,

        roundingRule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationBillingMonetaryResult {

        val daily =
            dailyPipeline
                .calculateBillingWeek(
                    workload
                )

        val weekly =
            weeklyOvertimeClassifier
                .classifyBilling(
                    daily
                )

        val seventhDay =
            seventhDayOvertimeClassifier
                .classifyBilling(
                    weekly
                )

        val holiday =
            holidayClassifier
                .classifyBilling(
                    seventhDay
                )

        val consolidated =
            bucketConsolidator
                .consolidateBilling(
                    holiday
                )

        val rounded =
            roundingProcessor
                .roundBilling(
                    result =
                        consolidated,

                    rule =
                        roundingRule,
                )

        return monetaryCalculator
            .calculateBilling(
                rounded
            )
    }
}

/**
 * Complete result returned by the Shift Hours Calculation engine.
 *
 * At this point Payroll and assigned Billing have passed through the entire
 * calculation pipeline and contain monetary results.
 *
 * Unassigned Billing is temporarily exposed at the Daily stage because it
 * cannot participate in Employee-based weekly accumulation.
 */
data class ShiftHoursCalculationEngineResult(
    val companyId:
    UUID,

    val targetShiftId:
    UUID,

    val targetShift:
    ShiftHoursCalculationInput,

    val payroll:
    List<
            ShiftHoursCalculationPayrollMonetaryResult
            >,

    val billing:
    List<
            ShiftHoursCalculationBillingMonetaryResult
            >,

    val unassignedBillingDaily:
    List<
            ShiftHoursCalculationBillingDailyShiftResult
            >,
)