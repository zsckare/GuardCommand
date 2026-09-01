package com.modules.schedule.shift.hours_calculation

import org.slf4j.LoggerFactory
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Temporary diagnostic logger for Shift Hours Calculation.
 *
 * This class exists so the calculation engine can be integrated before
 * persistence is implemented.
 *
 * IMPORTANT:
 *
 * This logger does not participate in any calculation and does not modify
 * results. It only renders the final in-memory calculation output.
 *
 * Once calculated results are persisted, this component can either be
 * removed or reduced to development-only diagnostics.
 */
class ShiftHoursCalculationConsoleLogger {

    private val logger =
        LoggerFactory.getLogger(
            ShiftHoursCalculationConsoleLogger::class.java
        )

    /**
     * Logs the complete result produced by one calculation execution.
     */
    fun log(
        result:
        ShiftHoursCalculationEngineResult,
    ) {

        logger.info(
            buildString {

                appendLine()
                appendLine(
                    "============================================================"
                )
                appendLine(
                    "SHIFT HOURS CALCULATION"
                )
                appendLine(
                    "============================================================"
                )

                appendLine(
                    "Company:      ${result.companyId}"
                )

                appendLine(
                    "Target Shift: ${result.targetShiftId}"
                )

                appendLine(
                    "Employee:     ${result.targetShift.employeeId ?: "UNASSIGNED"}"
                )

                appendLine(
                    "Client:       ${result.targetShift.clientId}"
                )

                appendLine(
                    "Location:     ${result.targetShift.locationId}"
                )

                appendLine(
                    "Published:    ${result.targetShift.publicationStatus}"
                )

                appendLine(
                    "Lifecycle:    ${result.targetShift.lifecycleStatus}"
                )

                appendLine()

                appendPayroll(
                    result =
                        result
                )

                appendBilling(
                    result =
                        result
                )

                appendUnassignedBilling(
                    result =
                        result
                )

                appendLine(
                    "============================================================"
                )
                appendLine(
                    "END SHIFT HOURS CALCULATION"
                )
                appendLine(
                    "============================================================"
                )
            }
        )
    }

    /**
     * Prints all Employee Payroll operational-week results.
     */
    private fun StringBuilder.appendPayroll(
        result:
        ShiftHoursCalculationEngineResult,
    ) {

        appendLine(
            "------------------------- PAYROLL --------------------------"
        )

        if (
            result.payroll.isEmpty()
        ) {

            appendLine(
                "No Payroll workloads."
            )

            appendLine()

            return
        }

        result.payroll.forEachIndexed {
                index,
                payroll ->

            appendLine(
                "Payroll Workload #${index + 1}"
            )

            appendLine(
                "Employee: ${payroll.employeeId}"
            )

            appendLine(
                "Rounding: ${payroll.roundingRule.mode} " +
                        "(${payroll.roundingRule.incrementSeconds}s)"
            )

            appendDuration(
                label =
                    "Exact",

                seconds =
                    payroll.exactSeconds,
            )

            appendDuration(
                label =
                    "Rounded",

                seconds =
                    payroll.roundedSeconds,
            )

            appendLine(
                "Total Amount: ${formatMoney(payroll.totalAmount)}"
            )

            appendLine()

            payroll.shifts.forEach { shift ->

                appendPayrollShift(
                    shift =
                        shift
                )
            }
        }
    }

    /**
     * Prints one Payroll Shift.
     */
    private fun StringBuilder.appendPayrollShift(
        shift:
        ShiftHoursCalculationPayrollMonetaryShiftResult,
    ) {

        appendLine(
            "  PAYROLL SHIFT ${shift.shiftId}"
        )

        appendLine(
            "  Rate: ${formatRate(shift.resolvedRate.rate)}"
        )

        appendLine(
            "  Rate Source: ${shift.resolvedRate.selectedSource ?: "NONE"}"
        )

        appendLine(
            "  Skipped: ${shift.skipped}"
        )

        if (
            shift.skipReason != null
        ) {
            appendLine(
                "  Skip Reason: ${shift.skipReason}"
            )
        }

        appendDuration(
            label =
                "  Exact",

            seconds =
                shift.exactSeconds,
        )

        appendDuration(
            label =
                "  Rounded",

            seconds =
                shift.roundedSeconds,
        )

        appendLine(
            "  Amount: ${formatMoney(shift.totalAmount)}"
        )

        if (
            shift.buckets.isEmpty()
        ) {

            appendLine(
                "  Buckets: none"
            )

            appendLine()

            return
        }

        appendLine(
            "  Buckets:"
        )

        shift.buckets.forEachIndexed {
                index,
                bucket ->

            appendBucket(
                index =
                    index,

                bucket =
                    bucket,
            )
        }

        appendLine()
    }

    /**
     * Prints assigned Billing Employee + Client workloads.
     */
    private fun StringBuilder.appendBilling(
        result:
        ShiftHoursCalculationEngineResult,
    ) {

        appendLine(
            "------------------------- BILLING --------------------------"
        )

        if (
            result.billing.isEmpty()
        ) {

            appendLine(
                "No assigned Billing workloads."
            )

            appendLine()

            return
        }

        result.billing.forEachIndexed {
                index,
                billing ->

            appendLine(
                "Billing Workload #${index + 1}"
            )

            appendLine(
                "Employee: ${billing.employeeId}"
            )

            appendLine(
                "Client:   ${billing.clientId}"
            )

            appendLine(
                "Rounding: ${billing.roundingRule.mode} " +
                        "(${billing.roundingRule.incrementSeconds}s)"
            )

            appendDuration(
                label =
                    "Exact",

                seconds =
                    billing.exactSeconds,
            )

            appendDuration(
                label =
                    "Rounded",

                seconds =
                    billing.roundedSeconds,
            )

            appendLine(
                "Total Amount: ${formatMoney(billing.totalAmount)}"
            )

            appendLine()

            billing.shifts.forEach { shift ->

                appendBillingShift(
                    shift =
                        shift,

                    indent =
                        "  ",
                )
            }
        }
    }

    /**
     * Prints Billing results for Shifts without an Employee assignment.
     */
    private fun StringBuilder.appendUnassignedBilling(
        result:
        ShiftHoursCalculationEngineResult,
    ) {

        appendLine(
            "------------------- UNASSIGNED BILLING --------------------"
        )

        if (
            result.unassignedBilling.isEmpty()
        ) {

            appendLine(
                "No unassigned Billing Shifts."
            )

            appendLine()

            return
        }

        result.unassignedBilling.forEach { shift ->

            appendBillingShift(
                shift =
                    shift,

                indent =
                    "",
            )
        }
    }

    /**
     * Prints one Billing Shift.
     */
    private fun StringBuilder.appendBillingShift(
        shift:
        ShiftHoursCalculationBillingMonetaryShiftResult,

        indent:
        String,
    ) {

        appendLine(
            "${indent}BILLING SHIFT ${shift.shiftId}"
        )

        appendLine(
            "${indent}Rate: ${formatRate(shift.resolvedRate.rate)}"
        )

        appendLine(
            "${indent}Rate Source: " +
                    "${shift.resolvedRate.selectedSource ?: "NONE"}"
        )

        appendLine(
            "${indent}Skipped: ${shift.skipped}"
        )

        if (
            shift.skipReason != null
        ) {
            appendLine(
                "${indent}Skip Reason: ${shift.skipReason}"
            )
        }

        appendDuration(
            label =
                "${indent}Exact",

            seconds =
                shift.exactSeconds,
        )

        appendDuration(
            label =
                "${indent}Rounded",

            seconds =
                shift.roundedSeconds,
        )

        appendLine(
            "${indent}Amount: ${formatMoney(shift.totalAmount)}"
        )

        if (
            shift.buckets.isEmpty()
        ) {

            appendLine(
                "${indent}Buckets: none"
            )

            appendLine()

            return
        }

        appendLine(
            "${indent}Buckets:"
        )

        shift.buckets.forEachIndexed {
                index,
                bucket ->

            appendBucket(
                index =
                    index,

                bucket =
                    bucket,

                indent =
                    "$indent  ",
            )
        }

        appendLine()
    }

    /**
     * Prints one final monetary bucket.
     *
     * A bucket represents time for which the complete financial
     * classification is identical.
     */
    private fun StringBuilder.appendBucket(
        index:
        Int,

        bucket:
        ShiftHoursCalculationMonetaryBucket,

        indent:
        String = "    ",
    ) {

        appendLine(
            "${indent}#${index + 1}"
        )

        appendLine(
            "${indent}  Base Classification: " +
                    bucket.key.baseClassification
        )

        appendLine(
            "${indent}  Weekly: " +
                    bucket.key.weeklyClassification
        )

        appendLine(
            "${indent}  Seventh Day: " +
                    bucket.key.seventhDayClassification
        )

        appendLine(
            "${indent}  Pyramid: " +
                    bucket.key.allowPyramidOvertime
        )

        if (
            bucket.key.holidays.isEmpty()
        ) {

            appendLine(
                "${indent}  Holidays: none"
            )

        } else {

            appendLine(
                "${indent}  Holidays:"
            )

            bucket.key.holidays.forEach { holiday ->

                appendLine(
                    "${indent}    - " +
                            "${holiday.name} " +
                            "(${holiday.date}) " +
                            "rateType=${holiday.rateType}"
                )
            }
        }

        appendDuration(
            label =
                "${indent}  Exact",

            seconds =
                bucket.exactSeconds,
        )

        appendDuration(
            label =
                "${indent}  Rounded",

            seconds =
                bucket.roundedSeconds,
        )

        appendLine(
            "${indent}  Rounding Adjustment: " +
                    "${bucket.roundingAdjustmentSeconds}s"
        )

        appendLine(
            "${indent}  Base Rate: " +
                    formatRate(
                        bucket.baseRate
                    )
        )

        appendLine(
            "${indent}  Daily Multiplier: " +
                    formatMultiplier(
                        bucket.dailyMultiplier
                    )
        )

        appendLine(
            "${indent}  Weekly Multiplier: " +
                    formatMultiplier(
                        bucket.weeklyMultiplier
                    )
        )

        appendLine(
            "${indent}  Seventh-Day Multiplier: " +
                    formatMultiplier(
                        bucket.seventhDayMultiplier
                    )
        )

        appendLine(
            "${indent}  Holiday Multiplier: " +
                    formatMultiplier(
                        bucket.holidayMultiplier
                    )
        )

        appendLine(
            "${indent}  Effective Multiplier: " +
                    formatMultiplier(
                        bucket.effectiveMultiplier
                    )
        )

        appendLine(
            "${indent}  Base Amount: " +
                    formatMoney(
                        bucket.baseAmount
                    )
        )

        appendLine(
            "${indent}  Daily Premium: " +
                    formatMoney(
                        bucket.dailyPremiumAmount
                    )
        )

        appendLine(
            "${indent}  Weekly Premium: " +
                    formatMoney(
                        bucket.weeklyPremiumAmount
                    )
        )

        appendLine(
            "${indent}  Seventh-Day Premium: " +
                    formatMoney(
                        bucket.seventhDayPremiumAmount
                    )
        )

        appendLine(
            "${indent}  Holiday Premium: " +
                    formatMoney(
                        bucket.holidayPremiumAmount
                    )
        )

        appendLine(
            "${indent}  Total: " +
                    formatMoney(
                        bucket.totalAmount
                    )
        )
    }

    /**
     * Prints seconds and their human-readable decimal-hour equivalent.
     *
     * This conversion is only for logging. It is never fed back into the
     * calculation engine.
     */
    private fun StringBuilder.appendDuration(
        label:
        String,

        seconds:
        Long,
    ) {

        appendLine(
            "$label: ${seconds}s (${formatHours(seconds)}h)"
        )
    }

    /**
     * Converts seconds to decimal hours for diagnostic display only.
     */
    private fun formatHours(
        seconds:
        Long,
    ): String {

        return BigDecimal.valueOf(
            seconds
        )
            .divide(
                SECONDS_PER_HOUR,
                DISPLAY_HOUR_SCALE,
                RoundingMode.HALF_UP,
            )
            .stripTrailingZeros()
            .toPlainString()
    }

    /**
     * Currency display formatting only.
     *
     * The calculation result itself retains its original precision.
     */
    private fun formatMoney(
        amount:
        BigDecimal,
    ): String {

        return "$" +
                amount
                    .setScale(
                        DISPLAY_MONEY_SCALE,
                        RoundingMode.HALF_UP,
                    )
                    .toPlainString()
    }

    private fun formatRate(
        rate:
        BigDecimal?,
    ): String {

        if (
            rate == null
        ) {
            return "NONE"
        }

        return "$" +
                rate
                    .stripTrailingZeros()
                    .toPlainString() +
                "/h"
    }

    private fun formatMultiplier(
        multiplier:
        BigDecimal,
    ): String {

        return multiplier
            .stripTrailingZeros()
            .toPlainString() +
                "x"
    }

    companion object {

        private val SECONDS_PER_HOUR =
            BigDecimal("3600")

        private const val DISPLAY_HOUR_SCALE =
            4

        private const val DISPLAY_MONEY_SCALE =
            2
    }
}