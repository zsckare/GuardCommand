package com.modules.schedule.shift.hours_calculation

import java.util.UUID

/**
 * Main orchestration entry point for Shift Hours Calculation.
 *
 * This class coordinates the complete calculation pipeline.
 *
 * Business rules remain inside their specialized components. The Engine only
 * decides the order in which those stages execute.
 *
 * Main pipeline:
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
 *
 * Payroll and Billing remain independent because they have different:
 *
 * - accumulation scopes,
 * - overtime rules,
 * - rounding policies,
 * - rates,
 * - monetary results.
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
     * Executes the complete Shift Hours Calculation pipeline for every
     * workload affected by one Shift mutation.
     *
     * Reassignment can affect the operational-week calculations of both:
     *
     * - the previous Employee,
     * - the current Employee.
     *
     * For that reason both Employee IDs can be supplied to the repository
     * calculation query.
     *
     * Payroll and Billing rounding rules are intentionally independent.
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
         * Load all raw Shift inputs affected by this mutation and prepare
         * their independent calculation workloads.
         *
         * Payroll:
         *
         * Employee + Operational Week.
         *
         * Billing:
         *
         * Employee + Client + Operational Week.
         *
         * Unassigned Billing:
         *
         * Individual Shifts without Employee-based OT accumulation.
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
         * Each Employee operational week is processed independently.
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
         * Each Employee + Client + operational week is processed
         * independently.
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
         * Unassigned Billing calculation.
         *
         * These Shifts still produce Billing calculations, but because there
         * is no Employee they cannot participate in:
         *
         * - Daily Employee OT,
         * - Weekly Employee OT,
         * - Seventh-Day Employee OT.
         *
         * They still participate in:
         *
         * - Break treatment,
         * - Regular / BASE / EXCLUDED classification,
         * - Holiday classification,
         * - Billing rounding,
         * - Billing monetary calculation.
         */
        val unassignedBillingResults =
            batch
                .unassignedBillingShifts
                .map { shift ->

                    calculateUnassignedBillingShift(
                        shift =
                            shift,

                        roundingRule =
                            billingRoundingRule,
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

            unassignedBilling =
                unassignedBillingResults,
        )
    }

    /**
     * Runs the complete Payroll calculation pipeline for one Employee
     * operational week.
     */
    private fun calculatePayrollWeek(
        workload:
        ShiftHoursCalculationPayrollEmployeeWeek,

        roundingRule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationPayrollMonetaryResult {

        /*
         * Resolve Payroll time, Breaks and Daily OT.
         *
         * Daily accumulation is shared by all Clients worked by this Employee
         * inside the operational week.
         */
        val daily =
            dailyPipeline
                .calculatePayrollWeek(
                    workload
                )

        /*
         * Apply Weekly OT / Double OT over the Daily classifications.
         */
        val weekly =
            weeklyOvertimeClassifier
                .classifyPayroll(
                    daily
                )

        /*
         * Determine Seventh-Day qualification and classify eligible ranges.
         */
        val seventhDay =
            seventhDayOvertimeClassifier
                .classifyPayroll(
                    weekly
                )

        /*
         * Overlay Contract Holidays using the Location timezone and
         * authoritative Payroll interval.
         */
        val holiday =
            holidayClassifier
                .classifyPayroll(
                    seventhDay
                )

        /*
         * Split every Shift into atomic pieces where no financial
         * classification changes inside a piece.
         */
        val consolidated =
            bucketConsolidator
                .consolidatePayroll(
                    holiday
                )

        /*
         * Apply the configured Payroll duration rounding policy only after
         * all temporal classifications are complete.
         */
        val rounded =
            roundingProcessor
                .roundPayroll(
                    result =
                        consolidated,

                    rule =
                        roundingRule,
                )

        /*
         * Resolve Payroll base rates and monetary premiums.
         */
        return monetaryCalculator
            .calculatePayroll(
                rounded
            )
    }

    /**
     * Runs the complete Billing calculation pipeline for one assigned
     * Employee + Client operational week.
     */
    private fun calculateBillingWeek(
        workload:
        ShiftHoursCalculationBillingEmployeeClientWeek,

        roundingRule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationBillingMonetaryResult {

        /*
         * Resolve Billing time, Breaks and Daily OT.
         *
         * Billing OT accumulation is isolated to this Employee + Client.
         */
        val daily =
            dailyPipeline
                .calculateBillingWeek(
                    workload
                )

        /*
         * Apply Billing Weekly OT classifications.
         */
        val weekly =
            weeklyOvertimeClassifier
                .classifyBilling(
                    daily
                )

        /*
         * Apply Billing Seventh-Day rules.
         */
        val seventhDay =
            seventhDayOvertimeClassifier
                .classifyBilling(
                    weekly
                )

        /*
         * Add Holiday classifications without replacing OT classifications.
         */
        val holiday =
            holidayClassifier
                .classifyBilling(
                    seventhDay
                )

        /*
         * Produce final atomic Billing pieces.
         */
        val consolidated =
            bucketConsolidator
                .consolidateBilling(
                    holiday
                )

        /*
         * Apply Billing-specific duration rounding.
         */
        val rounded =
            roundingProcessor
                .roundBilling(
                    result =
                        consolidated,

                    rule =
                        roundingRule,
                )

        /*
         * Resolve Billing rates and monetary values.
         */
        return monetaryCalculator
            .calculateBilling(
                rounded
            )
    }

    /**
     * Runs the complete Billing pipeline for one unassigned Shift.
     *
     * An unassigned Shift has no Employee and therefore cannot participate
     * in Employee-based overtime accumulation.
     *
     * We intentionally keep the Shift unassigned throughout the entire
     * pipeline instead of introducing a synthetic Employee identifier.
     */
    private fun calculateUnassignedBillingShift(
        shift:
        ShiftHoursCalculationBillingShift,

        roundingRule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationBillingMonetaryShiftResult {

        require(
            shift.input.employeeId == null
        ) {
            "calculateUnassignedBillingShift requires an unassigned Shift."
        }

        /*
         * Daily stage.
         *
         * The Daily Pipeline explicitly sets overtimeEligible=false for an
         * unassigned Shift.
         */
        val daily =
            dailyPipeline
                .calculateUnassignedBillingShift(
                    shift
                )

        /*
         * Weekly stage.
         *
         * Preserve the Weekly-stage model without advancing an Employee OT
         * accumulator or creating Weekly OT premiums.
         */
        val weekly =
            weeklyOvertimeClassifier
                .classifyUnassignedBillingShift(
                    daily
                )

        /*
         * Seventh-Day stage.
         *
         * Without an Employee there can be no seven-day Employee work
         * qualification.
         */
        val seventhDay =
            seventhDayOvertimeClassifier
                .classifyUnassignedBillingShift(
                    weekly
                )

        /*
         * Holiday remains fully applicable.
         *
         * Holiday classification depends on Contract Holiday configuration,
         * Location timezone and the effective Billing interval rather than on
         * Employee OT accumulation.
         */
        val holiday =
            holidayClassifier
                .classifyUnassignedBillingShift(
                    seventhDay
                )

        /*
         * Consolidation itself is Employee-independent.
         */
        val consolidated =
            bucketConsolidator
                .consolidateUnassignedBillingShift(
                    holiday
                )

        /*
         * Apply the same Billing rounding policy that assigned Billing Shifts
         * use.
         */
        val rounded =
            roundingProcessor
                .roundUnassignedBillingShift(
                    shift =
                        consolidated,

                    rule =
                        roundingRule,
                )

        /*
         * Calculate Billing money using the Location Billing rate and any
         * applicable Holiday treatment.
         */
        return monetaryCalculator
            .calculateUnassignedBillingShift(
                rounded
            )
    }
}

/**
 * Complete output produced by one Shift Hours Calculation execution.
 *
 * The triggering Shift can affect more than one Employee operational week,
 * especially after reassignment, which is why Payroll and Billing results
 * are lists rather than single values.
 */
data class ShiftHoursCalculationEngineResult(

    /**
     * Company that owns the calculation.
     */
    val companyId:
    UUID,

    /**
     * Shift mutation that triggered this calculation.
     */
    val targetShiftId:
    UUID,

    /**
     * Raw calculation input for the triggering Shift.
     *
     * Keeping this available is useful for later persistence and diagnostics.
     */
    val targetShift:
    ShiftHoursCalculationInput,

    /**
     * Complete Payroll monetary calculations.
     *
     * Scope:
     *
     * Employee + Operational Week.
     */
    val payroll:
    List<
            ShiftHoursCalculationPayrollMonetaryResult
            >,

    /**
     * Complete Billing monetary calculations for assigned Shifts.
     *
     * Scope:
     *
     * Employee + Client + Operational Week.
     */
    val billing:
    List<
            ShiftHoursCalculationBillingMonetaryResult
            >,

    /**
     * Complete Billing monetary calculations for Shifts that currently have
     * no Employee assignment.
     *
     * These Shifts never participate in Employee-based overtime
     * accumulation.
     */
    val unassignedBilling:
    List<
            ShiftHoursCalculationBillingMonetaryShiftResult
            >,
)