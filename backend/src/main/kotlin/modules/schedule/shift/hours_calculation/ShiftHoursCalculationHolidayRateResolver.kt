package com.modules.schedule.shift.hours_calculation

import java.math.BigDecimal

/**
 * Resolves the monetary treatment associated with a Contract Holiday.
 *
 * Current business rules:
 *
 * REGULAR
 * - Holiday hours are paid/billed using the normal calculated rate.
 * - No additional Holiday premium is applied.
 *
 * HOLIDAY
 * - Holiday hours use a 2.0x effective multiplier.
 *
 * The HOLIDAY multiplier is intentionally centralized here because it is
 * currently fixed but will later come from company/contract configuration.
 */
class ShiftHoursCalculationHolidayRateResolver {

    /**
     * Resolves the Holiday rate type returned by the database.
     */
    fun resolve(
        rateType:
        String,
    ): ShiftHoursCalculationHolidayRate {

        return when (
            rateType
                .trim()
                .uppercase()
        ) {

            REGULAR_RATE_TYPE ->
                ShiftHoursCalculationHolidayRate(
                    type =
                        ShiftHoursCalculationHolidayRateType.REGULAR,

                    multiplier =
                        REGULAR_MULTIPLIER,
                )

            HOLIDAY_RATE_TYPE ->
                ShiftHoursCalculationHolidayRate(
                    type =
                        ShiftHoursCalculationHolidayRateType.HOLIDAY,

                    multiplier =
                        HOLIDAY_MULTIPLIER,
                )

            else ->
                throw IllegalArgumentException(
                    "Unsupported holiday rate type: '$rateType'."
                )
        }
    }

    companion object {

        private const val REGULAR_RATE_TYPE =
            "REGULAR"

        private const val HOLIDAY_RATE_TYPE =
            "HOLIDAY"

        /**
         * Normal rate.
         */
        private val REGULAR_MULTIPLIER =
            BigDecimal.ONE

        /**
         * Temporary fixed Holiday multiplier.
         *
         * This will eventually be replaced by configurable data.
         */
        private val HOLIDAY_MULTIPLIER =
            BigDecimal("2.0")
    }
}

/**
 * Supported Holiday monetary treatments.
 */
enum class ShiftHoursCalculationHolidayRateType {
    REGULAR,
    HOLIDAY,
}

/**
 * Monetary treatment resolved for one Holiday.
 */
data class ShiftHoursCalculationHolidayRate(
    val type:
    ShiftHoursCalculationHolidayRateType,

    val multiplier:
    BigDecimal,
) {

    /**
     * Additional premium on top of the normal 1.0x base rate.
     *
     * Examples:
     *
     * REGULAR:
     * 1.0 - 1.0 = 0.0
     *
     * HOLIDAY:
     * 2.0 - 1.0 = 1.0
     */
    val premiumMultiplier:
            BigDecimal
        get() =
            multiplier.subtract(
                BigDecimal.ONE
            )
}