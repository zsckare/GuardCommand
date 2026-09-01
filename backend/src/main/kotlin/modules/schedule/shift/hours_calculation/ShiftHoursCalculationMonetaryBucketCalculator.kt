package com.modules.schedule.shift.hours_calculation

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Calculates monetary values for one rounded calculation bucket.
 *
 * Monetary calculations happen only after time classification and rounding.
 *
 * All duration arithmetic remains in seconds until this point.
 * Seconds are converted to decimal hours only when calculating money.
 */
class ShiftHoursCalculationMonetaryBucketCalculator(
    private val holidayRateResolver:
    ShiftHoursCalculationHolidayRateResolver =
        ShiftHoursCalculationHolidayRateResolver(),
) {

    /**
     * Calculates a Payroll bucket.
     *
     * Payroll overtime multipliers come from the State overtime rules.
     */
    fun calculatePayroll(
        bucket:
        ShiftHoursCalculationRoundedBucket,

        baseRate:
        BigDecimal,

        overtimeRules:
        ShiftHoursOvertimeRulesInput?,
    ): ShiftHoursCalculationMonetaryBucket {

        require(
            baseRate >= BigDecimal.ZERO
        ) {
            "Payroll base rate cannot be negative."
        }

        if (
            bucket.key.baseClassification ==
            ShiftHoursCalculationBaseBucket.EXCLUDED
        ) {
            return excludedBucket(
                bucket =
                    bucket,

                baseRate =
                    baseRate,
            )
        }

        val dailyMultiplier =
            resolvePayrollDailyMultiplier(
                bucket =
                    bucket,

                overtimeRules =
                    overtimeRules,
            )

        val weeklyMultiplier =
            resolvePayrollWeeklyMultiplier(
                bucket =
                    bucket,

                overtimeRules =
                    overtimeRules,
            )

        val seventhDayMultiplier =
            resolvePayrollSeventhDayMultiplier(
                bucket =
                    bucket,

                overtimeRules =
                    overtimeRules,
            )

        val holidayMultiplier =
            resolveHolidayMultiplier(
                bucket =
                    bucket,
            )

        return calculate(
            bucket =
                bucket,

            baseRate =
                baseRate,

            dailyMultiplier =
                dailyMultiplier,

            weeklyMultiplier =
                weeklyMultiplier,

            seventhDayMultiplier =
                seventhDayMultiplier,

            holidayMultiplier =
                holidayMultiplier,
        )
    }

    /**
     * Calculates a Billing bucket.
     *
     * Billing uses the Contract Version overtime multipliers.
     *
     * Daily / Weekly / Seventh-Day OT classifications all use the Contract
     * overtime multiplier.
     *
     * Daily / Weekly / Seventh-Day Double OT classifications all use the
     * Contract double-time multiplier.
     */
    fun calculateBilling(
        bucket:
        ShiftHoursCalculationRoundedBucket,

        baseRate:
        BigDecimal,

        overtimeMultiplier:
        BigDecimal?,

        doubleTimeMultiplier:
        BigDecimal?,
    ): ShiftHoursCalculationMonetaryBucket {

        require(
            baseRate >= BigDecimal.ZERO
        ) {
            "Billing base rate cannot be negative."
        }

        if (
            bucket.key.baseClassification ==
            ShiftHoursCalculationBaseBucket.EXCLUDED
        ) {
            return excludedBucket(
                bucket =
                    bucket,

                baseRate =
                    baseRate,
            )
        }

        val dailyMultiplier =
            when (
                bucket.key.baseClassification
            ) {

                ShiftHoursCalculationBaseBucket
                    .DAILY_OVERTIME ->
                    requireMultiplier(
                        multiplier =
                            overtimeMultiplier,

                        description =
                            "Billing overtime",
                    )

                ShiftHoursCalculationBaseBucket
                    .DAILY_DOUBLE_OVERTIME ->
                    requireMultiplier(
                        multiplier =
                            doubleTimeMultiplier,

                        description =
                            "Billing double-time",
                    )

                else ->
                    BigDecimal.ONE
            }

        val weeklyMultiplier =
            when (
                bucket.key.weeklyClassification
            ) {

                ShiftHoursCalculationWeeklyBucket
                    .WEEKLY_OVERTIME ->
                    requireMultiplier(
                        multiplier =
                            overtimeMultiplier,

                        description =
                            "Billing weekly overtime",
                    )

                ShiftHoursCalculationWeeklyBucket
                    .WEEKLY_DOUBLE_OVERTIME ->
                    requireMultiplier(
                        multiplier =
                            doubleTimeMultiplier,

                        description =
                            "Billing weekly double-time",
                    )

                ShiftHoursCalculationWeeklyBucket.NONE ->
                    BigDecimal.ONE
            }

        val seventhDayMultiplier =
            when (
                bucket.key.seventhDayClassification
            ) {

                ShiftHoursCalculationSeventhDayBucket
                    .SEVENTH_DAY_OVERTIME ->
                    requireMultiplier(
                        multiplier =
                            overtimeMultiplier,

                        description =
                            "Billing seventh-day overtime",
                    )

                ShiftHoursCalculationSeventhDayBucket
                    .SEVENTH_DAY_DOUBLE_OVERTIME ->
                    requireMultiplier(
                        multiplier =
                            doubleTimeMultiplier,

                        description =
                            "Billing seventh-day double-time",
                    )

                ShiftHoursCalculationSeventhDayBucket.NONE ->
                    BigDecimal.ONE
            }

        val holidayMultiplier =
            resolveHolidayMultiplier(
                bucket =
                    bucket,
            )

        return calculate(
            bucket =
                bucket,

            baseRate =
                baseRate,

            dailyMultiplier =
                dailyMultiplier,

            weeklyMultiplier =
                weeklyMultiplier,

            seventhDayMultiplier =
                seventhDayMultiplier,

            holidayMultiplier =
                holidayMultiplier,
        )
    }

    /**
     * Performs the common monetary calculation.
     *
     * Premiums are additive over the 1.0x base rate.
     *
     * Example:
     *
     * Daily OT = 1.5x
     * Holiday  = 2.0x
     *
     * Effective multiplier:
     *
     * 1.0
     * + (1.5 - 1.0)
     * + (2.0 - 1.0)
     * = 2.5x
     *
     * Weekly and Seventh-Day premiums are added only when those overlays
     * survived the previous classification stages.
     */
    private fun calculate(
        bucket:
        ShiftHoursCalculationRoundedBucket,

        baseRate:
        BigDecimal,

        dailyMultiplier:
        BigDecimal,

        weeklyMultiplier:
        BigDecimal,

        seventhDayMultiplier:
        BigDecimal,

        holidayMultiplier:
        BigDecimal,
    ): ShiftHoursCalculationMonetaryBucket {

        val dailyPremiumMultiplier =
            premiumOf(
                dailyMultiplier
            )

        val weeklyPremiumMultiplier =
            premiumOf(
                weeklyMultiplier
            )

        val seventhDayPremiumMultiplier =
            premiumOf(
                seventhDayMultiplier
            )

        val holidayPremiumMultiplier =
            premiumOf(
                holidayMultiplier
            )

        val effectiveMultiplier =
            BigDecimal.ONE
                .add(
                    dailyPremiumMultiplier
                )
                .add(
                    weeklyPremiumMultiplier
                )
                .add(
                    seventhDayPremiumMultiplier
                )
                .add(
                    holidayPremiumMultiplier
                )

        val baseAmount =
            amountFor(
                seconds =
                    bucket.roundedSeconds,

                hourlyRate =
                    baseRate,
            )

        val dailyPremiumAmount =
            amountFor(
                seconds =
                    bucket.roundedSeconds,

                hourlyRate =
                    baseRate.multiply(
                        dailyPremiumMultiplier
                    ),
            )

        val weeklyPremiumAmount =
            amountFor(
                seconds =
                    bucket.roundedSeconds,

                hourlyRate =
                    baseRate.multiply(
                        weeklyPremiumMultiplier
                    ),
            )

        val seventhDayPremiumAmount =
            amountFor(
                seconds =
                    bucket.roundedSeconds,

                hourlyRate =
                    baseRate.multiply(
                        seventhDayPremiumMultiplier
                    ),
            )

        val holidayPremiumAmount =
            amountFor(
                seconds =
                    bucket.roundedSeconds,

                hourlyRate =
                    baseRate.multiply(
                        holidayPremiumMultiplier
                    ),
            )

        val totalAmount =
            baseAmount
                .add(
                    dailyPremiumAmount
                )
                .add(
                    weeklyPremiumAmount
                )
                .add(
                    seventhDayPremiumAmount
                )
                .add(
                    holidayPremiumAmount
                )

        return ShiftHoursCalculationMonetaryBucket(
            key =
                bucket.key,

            exactSeconds =
                bucket.exactSeconds,

            roundedSeconds =
                bucket.roundedSeconds,

            roundingAdjustmentSeconds =
                bucket.adjustmentSeconds,

            baseRate =
                baseRate,

            dailyMultiplier =
                dailyMultiplier,

            weeklyMultiplier =
                weeklyMultiplier,

            seventhDayMultiplier =
                seventhDayMultiplier,

            holidayMultiplier =
                holidayMultiplier,

            effectiveMultiplier =
                effectiveMultiplier,

            baseAmount =
                baseAmount,

            dailyPremiumAmount =
                dailyPremiumAmount,

            weeklyPremiumAmount =
                weeklyPremiumAmount,

            seventhDayPremiumAmount =
                seventhDayPremiumAmount,

            holidayPremiumAmount =
                holidayPremiumAmount,

            totalAmount =
                totalAmount,
        )
    }

    /**
     * Resolves the Payroll Daily OT multiplier from the State rules.
     */
    private fun resolvePayrollDailyMultiplier(
        bucket:
        ShiftHoursCalculationRoundedBucket,

        overtimeRules:
        ShiftHoursOvertimeRulesInput?,
    ): BigDecimal {

        return when (
            bucket.key.baseClassification
        ) {

            ShiftHoursCalculationBaseBucket
                .DAILY_OVERTIME ->
                requireMultiplier(
                    multiplier =
                        overtimeRules
                            ?.dailyOtMultiplier,

                    description =
                        "Payroll daily overtime",
                )

            ShiftHoursCalculationBaseBucket
                .DAILY_DOUBLE_OVERTIME ->
                requireMultiplier(
                    multiplier =
                        overtimeRules
                            ?.dailyDoubleOtMultiplier,

                    description =
                        "Payroll daily double-time",
                )

            else ->
                BigDecimal.ONE
        }
    }

    /**
     * Resolves the Payroll Weekly OT overlay multiplier.
     */
    private fun resolvePayrollWeeklyMultiplier(
        bucket:
        ShiftHoursCalculationRoundedBucket,

        overtimeRules:
        ShiftHoursOvertimeRulesInput?,
    ): BigDecimal {

        return when (
            bucket.key.weeklyClassification
        ) {

            ShiftHoursCalculationWeeklyBucket
                .WEEKLY_OVERTIME ->
                requireMultiplier(
                    multiplier =
                        overtimeRules
                            ?.weeklyOtMultiplier,

                    description =
                        "Payroll weekly overtime",
                )

            ShiftHoursCalculationWeeklyBucket
                .WEEKLY_DOUBLE_OVERTIME ->
                requireMultiplier(
                    multiplier =
                        overtimeRules
                            ?.weeklyDoubleOtMultiplier,

                    description =
                        "Payroll weekly double-time",
                )

            ShiftHoursCalculationWeeklyBucket.NONE ->
                BigDecimal.ONE
        }
    }

    /**
     * Resolves the Payroll Seventh-Day OT overlay multiplier.
     */
    private fun resolvePayrollSeventhDayMultiplier(
        bucket:
        ShiftHoursCalculationRoundedBucket,

        overtimeRules:
        ShiftHoursOvertimeRulesInput?,
    ): BigDecimal {

        return when (
            bucket.key.seventhDayClassification
        ) {

            ShiftHoursCalculationSeventhDayBucket
                .SEVENTH_DAY_OVERTIME ->
                requireMultiplier(
                    multiplier =
                        overtimeRules
                            ?.seventhDayOtMultiplier,

                    description =
                        "Payroll seventh-day overtime",
                )

            ShiftHoursCalculationSeventhDayBucket
                .SEVENTH_DAY_DOUBLE_OVERTIME ->
                requireMultiplier(
                    multiplier =
                        overtimeRules
                            ?.seventhDayDoubleOtMultiplier,

                    description =
                        "Payroll seventh-day double-time",
                )

            ShiftHoursCalculationSeventhDayBucket.NONE ->
                BigDecimal.ONE
        }
    }

    /**
     * Resolves Holiday treatment for this entire atomic bucket.
     *
     * Multiple Holiday records could theoretically overlap the same second.
     * We do NOT add Holiday multipliers together.
     *
     * Instead, the highest applicable Holiday multiplier wins:
     *
     * REGULAR = 1.0x
     * HOLIDAY = 2.0x
     *
     * Therefore:
     *
     * REGULAR + HOLIDAY -> 2.0x
     *
     * not 3.0x.
     */
    private fun resolveHolidayMultiplier(
        bucket:
        ShiftHoursCalculationRoundedBucket,
    ): BigDecimal {

        if (
            bucket.key.holidays.isEmpty()
        ) {
            return BigDecimal.ONE
        }

        return bucket.key.holidays
            .map { holiday ->

                holidayRateResolver
                    .resolve(
                        holiday.rateType
                    )
                    .multiplier
            }
            .maxOrNull()
            ?: BigDecimal.ONE
    }

    /**
     * Converts an effective multiplier into only its premium portion.
     *
     * 1.0x -> 0.0
     * 1.5x -> 0.5
     * 2.0x -> 1.0
     */
    private fun premiumOf(
        multiplier:
        BigDecimal,
    ): BigDecimal {

        require(
            multiplier >= BigDecimal.ONE
        ) {
            "Multiplier cannot be lower than 1.0."
        }

        return multiplier.subtract(
            BigDecimal.ONE
        )
    }

    /**
     * Calculates money directly from seconds.
     *
     * amount =
     * seconds / 3600 * hourlyRate
     *
     * We intentionally keep a high internal decimal precision here.
     * Final currency rounding should happen later when the aggregate is
     * persisted or presented.
     */
    private fun amountFor(
        seconds:
        Long,

        hourlyRate:
        BigDecimal,
    ): BigDecimal {

        require(
            seconds >= 0L
        ) {
            "Duration seconds cannot be negative."
        }

        if (
            seconds == 0L ||
            hourlyRate.compareTo(
                BigDecimal.ZERO
            ) == 0
        ) {
            return BigDecimal.ZERO
        }

        return BigDecimal.valueOf(
            seconds
        )
            .multiply(
                hourlyRate
            )
            .divide(
                SECONDS_PER_HOUR,
                INTERNAL_MONEY_SCALE,
                RoundingMode.HALF_UP,
            )
    }

    /**
     * Returns a zero-value monetary bucket for excluded time.
     */
    private fun excludedBucket(
        bucket:
        ShiftHoursCalculationRoundedBucket,

        baseRate:
        BigDecimal,
    ): ShiftHoursCalculationMonetaryBucket {

        return ShiftHoursCalculationMonetaryBucket(
            key =
                bucket.key,

            exactSeconds =
                bucket.exactSeconds,

            roundedSeconds =
                bucket.roundedSeconds,

            roundingAdjustmentSeconds =
                bucket.adjustmentSeconds,

            baseRate =
                baseRate,

            dailyMultiplier =
                BigDecimal.ONE,

            weeklyMultiplier =
                BigDecimal.ONE,

            seventhDayMultiplier =
                BigDecimal.ONE,

            holidayMultiplier =
                BigDecimal.ONE,

            effectiveMultiplier =
                BigDecimal.ZERO,

            baseAmount =
                BigDecimal.ZERO,

            dailyPremiumAmount =
                BigDecimal.ZERO,

            weeklyPremiumAmount =
                BigDecimal.ZERO,

            seventhDayPremiumAmount =
                BigDecimal.ZERO,

            holidayPremiumAmount =
                BigDecimal.ZERO,

            totalAmount =
                BigDecimal.ZERO,
        )
    }

    private fun requireMultiplier(
        multiplier:
        BigDecimal?,

        description:
        String,
    ): BigDecimal {

        requireNotNull(
            multiplier
        ) {
            "$description multiplier is required for the classified bucket."
        }

        require(
            multiplier >= BigDecimal.ONE
        ) {
            "$description multiplier cannot be lower than 1.0."
        }

        return multiplier
    }

    companion object {

        private val SECONDS_PER_HOUR =
            BigDecimal("3600")

        /**
         * Internal monetary precision.
         *
         * This is NOT the final currency scale.
         */
        private const val INTERNAL_MONEY_SCALE =
            12
    }
}

/**
 * Monetary representation of one rounded classification bucket.
 *
 * The individual premium amounts are intentionally retained instead of only
 * returning totalAmount. This makes every calculated value auditable.
 */
data class ShiftHoursCalculationMonetaryBucket(
    val key:
    ShiftHoursCalculationBucketKey,

    val exactSeconds:
    Long,

    val roundedSeconds:
    Long,

    val roundingAdjustmentSeconds:
    Long,

    val baseRate:
    BigDecimal,

    val dailyMultiplier:
    BigDecimal,

    val weeklyMultiplier:
    BigDecimal,

    val seventhDayMultiplier:
    BigDecimal,

    val holidayMultiplier:
    BigDecimal,

    val effectiveMultiplier:
    BigDecimal,

    val baseAmount:
    BigDecimal,

    val dailyPremiumAmount:
    BigDecimal,

    val weeklyPremiumAmount:
    BigDecimal,

    val seventhDayPremiumAmount:
    BigDecimal,

    val holidayPremiumAmount:
    BigDecimal,

    val totalAmount:
    BigDecimal,
)