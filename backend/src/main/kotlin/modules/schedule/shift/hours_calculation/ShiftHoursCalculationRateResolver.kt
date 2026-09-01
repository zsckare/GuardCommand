package com.modules.schedule.shift.hours_calculation

import java.math.BigDecimal

/**
 * Resolves the base rates used by Shift Hours Calculation.
 *
 * IMPORTANT BUSINESS RULE:
 *
 * When more than one applicable rate exists for the same calculation side,
 * GuardCommand ALWAYS uses the highest rate.
 *
 * Payroll and Billing rates are independent domains:
 *
 * Payroll:
 * - Employee hourly rate
 * - Location pay rate
 * - Future Payroll-specific rates
 *
 * Billing:
 * - Location bill rate
 * - Future Billing-specific rates
 *
 * Payroll rates must never participate in Billing rate selection and
 * Billing rates must never participate in Payroll rate selection.
 */
class ShiftHoursCalculationRateResolver {

    /**
     * Resolves the Payroll base rate.
     *
     * Current candidates:
     *
     * - Employee hourly rate
     * - Location pay rate
     *
     * The highest non-null applicable rate wins.
     */
    fun resolvePayrollBaseRate(
        input:
        ShiftHoursCalculationInput,
    ): ShiftHoursCalculationResolvedRate {

        val candidates =
            buildList {

                input.employeeHourlyRate
                    ?.let { rate ->

                        add(
                            ShiftHoursCalculationRateCandidate(
                                source =
                                    ShiftHoursCalculationRateSource
                                        .EMPLOYEE_HOURLY_RATE,

                                rate =
                                    rate,
                            )
                        )
                    }

                input.locationPayRate
                    ?.let { rate ->

                        add(
                            ShiftHoursCalculationRateCandidate(
                                source =
                                    ShiftHoursCalculationRateSource
                                        .LOCATION_PAY_RATE,

                                rate =
                                    rate,
                            )
                        )
                    }
            }

        return resolveHighestRate(
            calculationSide =
                ShiftHoursCalculationRateSide.PAYROLL,

            candidates =
                candidates,
        )
    }

    fun resolveBillingBaseRate(
        input:
        ShiftHoursCalculationInput,
    ): ShiftHoursCalculationResolvedRate {

        val candidates =
            buildList {

                input.locationBillRate
                    ?.let { rate ->

                        add(
                            ShiftHoursCalculationRateCandidate(
                                source =
                                    ShiftHoursCalculationRateSource
                                        .LOCATION_BILL_RATE,

                                rate =
                                    rate,
                            )
                        )
                    }
            }

        return resolveHighestRate(
            calculationSide =
                ShiftHoursCalculationRateSide.BILLING,

            candidates =
                candidates,
        )
    }
    /**
     * Selects the highest applicable rate.
     *
     * No precedence is based on source ordering.
     *
     * Example:
     *
     * Employee rate = 18.00
     * Location rate = 20.00
     *
     * Result:
     *
     * baseRate = 20.00
     */
    private fun resolveHighestRate(
        calculationSide:
        ShiftHoursCalculationRateSide,

        candidates:
        List<ShiftHoursCalculationRateCandidate>,
    ): ShiftHoursCalculationResolvedRate {

        candidates.forEach {

            require(
                it.rate >=
                        BigDecimal.ZERO
            ) {
                "Rate '${it.source}' cannot be negative."
            }
        }

        val selected =
            candidates.maxWithOrNull(
                compareBy<
                        ShiftHoursCalculationRateCandidate
                        > {
                    it.rate
                }.thenBy {
                    it.source.ordinal
                }
            )

        return ShiftHoursCalculationResolvedRate(
            side =
                calculationSide,

            rate =
                selected?.rate,

            selectedSource =
                selected?.source,

            candidates =
                candidates.sortedWith(
                    compareByDescending<
                            ShiftHoursCalculationRateCandidate
                            > {
                        it.rate
                    }.thenBy {
                        it.source.ordinal
                    }
                ),
        )
    }
}

/**
 * Identifies which financial side requested a base rate.
 */
enum class ShiftHoursCalculationRateSide {
    PAYROLL,
    BILLING,
}

/**
 * Identifies the origin of an applicable rate.
 *
 * Keeping the source is useful for:
 *
 * - diagnostics,
 * - auditing,
 * - future persisted calculation details.
 */
enum class ShiftHoursCalculationRateSource {
    EMPLOYEE_HOURLY_RATE,
    LOCATION_PAY_RATE,
    LOCATION_BILL_RATE,
}

/**
 * One rate that participated in base-rate selection.
 */
data class ShiftHoursCalculationRateCandidate(
    val source:
    ShiftHoursCalculationRateSource,

    val rate:
    BigDecimal,
)

/**
 * Result of the base-rate selection.
 *
 * rate can be null when no applicable rate was available.
 *
 * We intentionally do not silently convert missing rates to zero because a
 * missing configured rate and an explicit 0.00 rate are different business
 * situations.
 */
data class ShiftHoursCalculationResolvedRate(
    val side:
    ShiftHoursCalculationRateSide,

    val rate:
    BigDecimal?,

    val selectedSource:
    ShiftHoursCalculationRateSource?,

    val candidates:
    List<ShiftHoursCalculationRateCandidate>,
) {

    val hasRate:
            Boolean
        get() =
            rate != null
}