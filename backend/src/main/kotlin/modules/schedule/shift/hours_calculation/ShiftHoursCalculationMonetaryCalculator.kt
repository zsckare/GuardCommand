package com.modules.schedule.shift.hours_calculation

import java.math.BigDecimal
import java.util.UUID

/**
 * Converts rounded Shift Hours Calculation results into monetary results.
 *
 * This stage runs after:
 *
 * Time resolution
 * -> segmentation
 * -> breaks
 * -> Daily OT
 * -> Weekly OT
 * -> Seventh-Day OT
 * -> Holiday
 * -> bucket consolidation
 * -> duration rounding
 * -> monetary calculation
 *
 * Payroll and Billing remain completely independent.
 */
class ShiftHoursCalculationMonetaryCalculator(
    private val rateResolver:
    ShiftHoursCalculationRateResolver =
        ShiftHoursCalculationRateResolver(),

    private val bucketCalculator:
    ShiftHoursCalculationMonetaryBucketCalculator =
        ShiftHoursCalculationMonetaryBucketCalculator(),
) {

    /**
     * Calculates all Payroll monetary values for one Employee operational week.
     */
    fun calculatePayroll(
        result:
        ShiftHoursCalculationPayrollRoundedResult,
    ): ShiftHoursCalculationPayrollMonetaryResult {

        val shifts =
            result.shifts.map { shift ->

                calculatePayrollShift(
                    shift =
                        shift,
                )
            }

        return ShiftHoursCalculationPayrollMonetaryResult(
            employeeId =
                result.employeeId,

            roundingRule =
                result.roundingRule,

            shifts =
                shifts,

            exactSeconds =
                shifts.sumOf {
                    it.exactSeconds
                },

            roundedSeconds =
                shifts.sumOf {
                    it.roundedSeconds
                },

            totalAmount =
                sumMoney(
                    shifts.map {
                        it.totalAmount
                    }
                ),
        )
    }

    /**
     * Calculates all Billing monetary values for one Employee + Client
     * operational week.
     */
    fun calculateBilling(
        result:
        ShiftHoursCalculationBillingRoundedResult,
    ): ShiftHoursCalculationBillingMonetaryResult {

        val shifts =
            result.shifts.map { shift ->

                calculateBillingShift(
                    shift =
                        shift,
                )
            }

        return ShiftHoursCalculationBillingMonetaryResult(
            employeeId =
                result.employeeId,

            clientId =
                result.clientId,

            roundingRule =
                result.roundingRule,

            shifts =
                shifts,

            exactSeconds =
                shifts.sumOf {
                    it.exactSeconds
                },

            roundedSeconds =
                shifts.sumOf {
                    it.roundedSeconds
                },

            totalAmount =
                sumMoney(
                    shifts.map {
                        it.totalAmount
                    }
                ),
        )
    }

    /**
     * Calculates one Payroll Shift.
     *
     * billableOnly Shifts intentionally produce no Payroll monetary result.
     */
    private fun calculatePayrollShift(
        shift:
        ShiftHoursCalculationPayrollRoundedShiftResult,
    ): ShiftHoursCalculationPayrollMonetaryShiftResult {

        val resolvedRate =
            rateResolver
                .resolvePayrollBaseRate(
                    shift.input
                )

        if (
            shift.input.billableOnly
        ) {

            return ShiftHoursCalculationPayrollMonetaryShiftResult(
                shiftId =
                    shift.shiftId,

                resolvedRate =
                    resolvedRate,

                buckets =
                    emptyList(),

                exactSeconds =
                    0L,

                roundedSeconds =
                    0L,

                totalAmount =
                    BigDecimal.ZERO,

                skipped =
                    true,

                skipReason =
                    ShiftHoursCalculationMonetarySkipReason
                        .BILLABLE_ONLY,
            )
        }

        val baseRate =
            resolvedRate.rate

        if (
            baseRate == null
        ) {

            return ShiftHoursCalculationPayrollMonetaryShiftResult(
                shiftId =
                    shift.shiftId,

                resolvedRate =
                    resolvedRate,

                buckets =
                    emptyList(),

                exactSeconds =
                    shift.buckets.sumOf {
                        it.exactSeconds
                    },

                roundedSeconds =
                    shift.buckets.sumOf {
                        it.roundedSeconds
                    },

                totalAmount =
                    BigDecimal.ZERO,

                skipped =
                    true,

                skipReason =
                    ShiftHoursCalculationMonetarySkipReason
                        .MISSING_BASE_RATE,
            )
        }

        val buckets =
            shift.buckets.map { bucket ->

                bucketCalculator
                    .calculatePayroll(
                        bucket =
                            bucket,

                        baseRate =
                            baseRate,

                        overtimeRules =
                            shift.input.overtimeRules,
                    )
            }

        return ShiftHoursCalculationPayrollMonetaryShiftResult(
            shiftId =
                shift.shiftId,

            resolvedRate =
                resolvedRate,

            buckets =
                buckets,

            exactSeconds =
                buckets.sumOf {
                    it.exactSeconds
                },

            roundedSeconds =
                buckets.sumOf {
                    it.roundedSeconds
                },

            totalAmount =
                sumMoney(
                    buckets.map {
                        it.totalAmount
                    }
                ),

            skipped =
                false,

            skipReason =
                null,
        )
    }

    /**
     * Calculates one Billing Shift.
     *
     * billableOnly affects Payroll only, so Billing continues normally.
     *
     * billableOt has already affected classification upstream. If Billing OT
     * was disabled, those premium classifications should not exist here.
     */
    private fun calculateBillingShift(
        shift:
        ShiftHoursCalculationBillingRoundedShiftResult,
    ): ShiftHoursCalculationBillingMonetaryShiftResult {

        val resolvedRate =
            rateResolver
                .resolveBillingBaseRate(
                    shift.input
                )

        val baseRate =
            resolvedRate.rate

        if (
            baseRate == null
        ) {

            return ShiftHoursCalculationBillingMonetaryShiftResult(
                shiftId =
                    shift.shiftId,

                resolvedRate =
                    resolvedRate,

                buckets =
                    emptyList(),

                exactSeconds =
                    shift.buckets.sumOf {
                        it.exactSeconds
                    },

                roundedSeconds =
                    shift.buckets.sumOf {
                        it.roundedSeconds
                    },

                totalAmount =
                    BigDecimal.ZERO,

                skipped =
                    true,

                skipReason =
                    ShiftHoursCalculationMonetarySkipReason
                        .MISSING_BASE_RATE,
            )
        }

        val buckets =
            shift.buckets.map { bucket ->

                bucketCalculator
                    .calculateBilling(
                        bucket =
                            bucket,

                        baseRate =
                            baseRate,

                        overtimeMultiplier =
                            shift.input
                                .contractOvertimeMultiplier,

                        doubleTimeMultiplier =
                            shift.input
                                .contractDoubleTimeMultiplier,
                    )
            }

        return ShiftHoursCalculationBillingMonetaryShiftResult(
            shiftId =
                shift.shiftId,

            resolvedRate =
                resolvedRate,

            buckets =
                buckets,

            exactSeconds =
                buckets.sumOf {
                    it.exactSeconds
                },

            roundedSeconds =
                buckets.sumOf {
                    it.roundedSeconds
                },

            totalAmount =
                sumMoney(
                    buckets.map {
                        it.totalAmount
                    }
                ),

            skipped =
                false,

            skipReason =
                null,
        )
    }

    /**
     * Adds monetary values without applying final currency rounding.
     *
     * Currency rounding belongs to the persistence/presentation boundary,
     * not to individual calculation fragments.
     */
    private fun sumMoney(
        amounts:
        Iterable<BigDecimal>,
    ): BigDecimal {

        return amounts.fold(
            BigDecimal.ZERO
        ) { total, amount ->

            total.add(
                amount
            )
        }
    }
}

/**
 * Explains why a Shift did not produce monetary values.
 */
enum class ShiftHoursCalculationMonetarySkipReason {

    /**
     * Shift participates only in Billing.
     */
    BILLABLE_ONLY,

    /**
     * No applicable Payroll/Billing base rate could be resolved.
     */
    MISSING_BASE_RATE,
}

/**
 * Payroll monetary result for one Shift.
 */
data class ShiftHoursCalculationPayrollMonetaryShiftResult(
    val shiftId:
    UUID,

    val resolvedRate:
    ShiftHoursCalculationResolvedRate,

    val buckets:
    List<ShiftHoursCalculationMonetaryBucket>,

    val exactSeconds:
    Long,

    val roundedSeconds:
    Long,

    val totalAmount:
    BigDecimal,

    val skipped:
    Boolean,

    val skipReason:
    ShiftHoursCalculationMonetarySkipReason?,
)

/**
 * Payroll monetary result for one Employee operational week.
 */
data class ShiftHoursCalculationPayrollMonetaryResult(
    val employeeId:
    UUID,

    val roundingRule:
    ShiftHoursCalculationRoundingRule,

    val shifts:
    List<ShiftHoursCalculationPayrollMonetaryShiftResult>,

    val exactSeconds:
    Long,

    val roundedSeconds:
    Long,

    val totalAmount:
    BigDecimal,
)

/**
 * Billing monetary result for one Shift.
 */
data class ShiftHoursCalculationBillingMonetaryShiftResult(
    val shiftId:
    UUID,

    val resolvedRate:
    ShiftHoursCalculationResolvedRate,

    val buckets:
    List<ShiftHoursCalculationMonetaryBucket>,

    val exactSeconds:
    Long,

    val roundedSeconds:
    Long,

    val totalAmount:
    BigDecimal,

    val skipped:
    Boolean,

    val skipReason:
    ShiftHoursCalculationMonetarySkipReason?,
)

/**
 * Billing monetary result for one Employee + Client operational week.
 */
data class ShiftHoursCalculationBillingMonetaryResult(
    val employeeId:
    UUID?,

    val clientId:
    UUID,

    val roundingRule:
    ShiftHoursCalculationRoundingRule,

    val shifts:
    List<ShiftHoursCalculationBillingMonetaryShiftResult>,

    val exactSeconds:
    Long,

    val roundedSeconds:
    Long,

    val totalAmount:
    BigDecimal,
)