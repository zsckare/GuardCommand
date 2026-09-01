package com.modules.schedule.shift.hours_calculation

import java.time.LocalDateTime
import java.util.UUID

/**
 * Supported rounding modes for Shift Hours Calculation.
 *
 * Rounding is intentionally applied AFTER all time classification.
 *
 * We never round Clock In / Clock Out before Daily, Weekly, Seventh-Day
 * or Holiday classification.
 */
enum class ShiftHoursCalculationRoundingMode {

    /**
     * Preserve exact calculated seconds.
     */
    NONE,

    /**
     * Round to the nearest configured increment.
     *
     * Exactly half of the increment rounds upward.
     */
    NEAREST,

    /**
     * Always round down to the previous increment.
     */
    FLOOR,

    /**
     * Always round up to the next increment.
     */
    CEILING,
}

/**
 * One explicit rounding rule.
 *
 * Examples:
 *
 * No rounding:
 *
 * mode = NONE
 *
 * Nearest 15 minutes:
 *
 * mode = NEAREST
 * incrementSeconds = 900
 *
 * Floor to 6 minutes:
 *
 * mode = FLOOR
 * incrementSeconds = 360
 */
data class ShiftHoursCalculationRoundingRule(
    val mode:
    ShiftHoursCalculationRoundingMode,

    val incrementSeconds:
    Long,
) {

    init {

        when (
            mode
        ) {

            ShiftHoursCalculationRoundingMode.NONE -> {
                require(
                    incrementSeconds >= 0L
                ) {
                    "Rounding increment cannot be negative."
                }
            }

            else -> {
                require(
                    incrementSeconds > 0L
                ) {
                    "Rounding increment must be greater than zero."
                }
            }
        }
    }

    companion object {

        fun none():
                ShiftHoursCalculationRoundingRule =
            ShiftHoursCalculationRoundingRule(
                mode =
                    ShiftHoursCalculationRoundingMode.NONE,

                incrementSeconds =
                    0L,
            )
    }
}

/**
 * Applies rounding to already consolidated Shift Hours Calculation pieces.
 *
 * IMPORTANT:
 *
 * This implementation rounds each FINAL CLASSIFICATION BUCKET TOTAL,
 * not every individual piece independently.
 *
 * Example:
 *
 * Regular pieces:
 *
 * 14m 31s
 * 15m 31s
 *
 * We first sum:
 *
 * 30m 02s
 *
 * Then apply the configured rounding rule.
 *
 * This avoids accumulating rounding errors from many small timeline pieces.
 */
class ShiftHoursCalculationRoundingProcessor {

    /**
     * Applies one Payroll rounding rule to an Employee operational week.
     */
    fun roundPayroll(
        result:
        ShiftHoursCalculationPayrollConsolidatedResult,

        rule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationPayrollRoundedResult {

        val shifts =
            result.shifts.map { shift ->

                roundPayrollShift(
                    shift =
                        shift,

                    rule =
                        rule,
                )
            }

        return ShiftHoursCalculationPayrollRoundedResult(
            employeeId =
                result.employeeId,

            weekRangeStart =
                result.weekRangeStart,

            weekRangeEnd =
                result.weekRangeEnd,

            roundingRule =
                rule,

            shifts =
                shifts,
        )
    }

    /**
     * Applies one Billing rounding rule to an Employee + Client week.
     *
     * Payroll and Billing intentionally receive independent rules.
     */
    fun roundBilling(
        result:
        ShiftHoursCalculationBillingConsolidatedResult,

        rule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationBillingRoundedResult {

        val shifts =
            result.shifts.map { shift ->

                roundBillingShift(
                    shift =
                        shift,

                    rule =
                        rule,
                )
            }

        return ShiftHoursCalculationBillingRoundedResult(
            employeeId =
                result.employeeId,

            clientId =
                result.clientId,

            weekRangeStart =
                result.weekRangeStart,

            weekRangeEnd =
                result.weekRangeEnd,

            roundingRule =
                rule,

            shifts =
                shifts,
        )
    }
    /**
     * Rounds one unassigned Billing Shift.
     *
     * Unassigned Billing does not belong to an Employee + Client weekly
     * workload, but duration rounding itself is Employee-independent.
     *
     * The same Billing rounding policy used by assigned Shifts applies here.
     */
    fun roundUnassignedBillingShift(
        shift:
        ShiftHoursCalculationBillingConsolidatedShiftResult,

        rule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationBillingRoundedShiftResult {

        require(
            shift.input.employeeId == null
        ) {
            "roundUnassignedBillingShift requires an unassigned Shift."
        }

        require(
            !shift.overtimeEligible
        ) {
            "An unassigned Billing Shift cannot be overtime eligible."
        }

        return roundBillingShift(
            shift =
                shift,

            rule =
                rule,
        )
    }

    private fun roundPayrollShift(
        shift:
        ShiftHoursCalculationPayrollConsolidatedShiftResult,

        rule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationPayrollRoundedShiftResult {

        val buckets =
            buildRoundedBuckets(
                segments =
                    shift.segments,

                rule =
                    rule,
            )

        return ShiftHoursCalculationPayrollRoundedShiftResult(
            shiftId =
                shift.shiftId,

            input =
                shift.input,

            worked =
                shift.worked,

            accumulatesOvertime =
                shift.accumulatesOvertime,

            buckets =
                buckets,
        )
    }

    private fun roundBillingShift(
        shift:
        ShiftHoursCalculationBillingConsolidatedShiftResult,

        rule:
        ShiftHoursCalculationRoundingRule,
    ): ShiftHoursCalculationBillingRoundedShiftResult {

        val buckets =
            buildRoundedBuckets(
                segments =
                    shift.segments,

                rule =
                    rule,
            )

        return ShiftHoursCalculationBillingRoundedShiftResult(
            shiftId =
                shift.shiftId,

            input =
                shift.input,

            worked =
                shift.worked,

            overtimeEligible =
                shift.overtimeEligible,

            buckets =
                buckets,
        )
    }

    /**
     * Groups atomic pieces by their complete classification signature.
     *
     * A bucket keeps Daily/Weekly/Seventh-Day/Holiday dimensions separate.
     *
     * This is important when pyramiding is enabled.
     */
    private fun buildRoundedBuckets(
        segments:
        List<ShiftHoursCalculationConsolidatedSegment>,

        rule:
        ShiftHoursCalculationRoundingRule,
    ): List<ShiftHoursCalculationRoundedBucket> {

        val grouped =
            segments
                .flatMap {
                    it.pieces
                }
                .groupBy {
                    ShiftHoursCalculationBucketKey(
                        baseClassification =
                            it.baseClassification,

                        weeklyClassification =
                            it.weeklyClassification,

                        seventhDayClassification =
                            it.seventhDayClassification,

                        holidays =
                            it.holidays
                                .sortedBy { holiday ->
                                    holiday.holidayId
                                        .toString()
                                },

                        allowPyramidOvertime =
                            it.allowPyramidOvertime,
                    )
                }

        return grouped
            .map {
                    (
                        key,
                        pieces,
                    ) ->

                val exactSeconds =
                    pieces.sumOf {
                        it.durationSeconds
                    }

                val roundedSeconds =
                    roundSeconds(
                        seconds =
                            exactSeconds,

                        rule =
                            rule,
                    )

                ShiftHoursCalculationRoundedBucket(
                    key =
                        key,

                    exactSeconds =
                        exactSeconds,

                    roundedSeconds =
                        roundedSeconds,

                    adjustmentSeconds =
                        roundedSeconds -
                                exactSeconds,
                )
            }
            .sortedWith(
                compareBy<
                        ShiftHoursCalculationRoundedBucket
                        > {
                    it.key
                        .baseClassification
                        .ordinal
                }.thenBy {
                    it.key
                        .weeklyClassification
                        .ordinal
                }.thenBy {
                    it.key
                        .seventhDayClassification
                        .ordinal
                }.thenBy {
                    it.key
                        .holidays
                        .joinToString(
                            separator = ","
                        ) { holiday ->
                            holiday.holidayId
                                .toString()
                        }
                }
            )
    }

    /**
     * Applies the configured rounding rule to an exact second count.
     */
    fun roundSeconds(
        seconds:
        Long,

        rule:
        ShiftHoursCalculationRoundingRule,
    ): Long {

        require(
            seconds >= 0L
        ) {
            "Cannot round a negative duration."
        }

        if (
            seconds == 0L ||
            rule.mode ==
            ShiftHoursCalculationRoundingMode.NONE
        ) {
            return seconds
        }

        val increment =
            rule.incrementSeconds

        val quotient =
            seconds /
                    increment

        val remainder =
            seconds %
                    increment

        return when (
            rule.mode
        ) {

            ShiftHoursCalculationRoundingMode.NONE ->
                seconds

            ShiftHoursCalculationRoundingMode.FLOOR ->
                Math.multiplyExact(
                    quotient,
                    increment,
                )

            ShiftHoursCalculationRoundingMode.CEILING -> {

                if (
                    remainder == 0L
                ) {
                    seconds
                } else {
                    Math.multiplyExact(
                        Math.addExact(
                            quotient,
                            1L,
                        ),
                        increment,
                    )
                }
            }

            ShiftHoursCalculationRoundingMode.NEAREST -> {

                /*
                 * Avoid floating-point arithmetic.
                 *
                 * remainder * 2 >= increment means half-or-more rounds up.
                 */
                val roundUp =
                    remainder >=
                            (
                                    increment -
                                            remainder
                                    )

                if (
                    roundUp
                ) {
                    Math.multiplyExact(
                        Math.addExact(
                            quotient,
                            1L,
                        ),
                        increment,
                    )
                } else {
                    Math.multiplyExact(
                        quotient,
                        increment,
                    )
                }
            }
        }
    }
}

/**
 * Complete classification signature used for rounding and later monetary
 * processing.
 */
data class ShiftHoursCalculationBucketKey(
    val baseClassification:
    ShiftHoursCalculationBaseBucket,

    val weeklyClassification:
    ShiftHoursCalculationWeeklyBucket,

    val seventhDayClassification:
    ShiftHoursCalculationSeventhDayBucket,

    val holidays:
    List<ShiftHoursCalculationHolidayBucket>,

    val allowPyramidOvertime:
    Boolean,
)

/**
 * Exact and rounded duration for one complete classification bucket.
 */
data class ShiftHoursCalculationRoundedBucket(
    val key:
    ShiftHoursCalculationBucketKey,

    val exactSeconds:
    Long,

    val roundedSeconds:
    Long,

    /**
     * Positive = rounding added time.
     * Negative = rounding removed time.
     */
    val adjustmentSeconds:
    Long,
)

data class ShiftHoursCalculationPayrollRoundedShiftResult(
    val shiftId:
    UUID,

    val input:
    ShiftHoursCalculationInput,

    val worked:
    Boolean,

    val accumulatesOvertime:
    Boolean,

    val buckets:
    List<ShiftHoursCalculationRoundedBucket>,
) {

    val exactSeconds:
            Long
        get() =
            buckets.sumOf {
                it.exactSeconds
            }

    val roundedSeconds:
            Long
        get() =
            buckets.sumOf {
                it.roundedSeconds
            }

    val roundingAdjustmentSeconds:
            Long
        get() =
            roundedSeconds -
                    exactSeconds
}

data class ShiftHoursCalculationBillingRoundedShiftResult(
    val shiftId:
    UUID,

    val input:
    ShiftHoursCalculationInput,

    val worked:
    Boolean,

    val overtimeEligible:
    Boolean,

    val buckets:
    List<ShiftHoursCalculationRoundedBucket>,
) {

    val exactSeconds:
            Long
        get() =
            buckets.sumOf {
                it.exactSeconds
            }

    val roundedSeconds:
            Long
        get() =
            buckets.sumOf {
                it.roundedSeconds
            }

    val roundingAdjustmentSeconds:
            Long
        get() =
            roundedSeconds -
                    exactSeconds
}

data class ShiftHoursCalculationPayrollRoundedResult(
    val employeeId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val roundingRule:
    ShiftHoursCalculationRoundingRule,

    val shifts:
    List<ShiftHoursCalculationPayrollRoundedShiftResult>,
)

data class ShiftHoursCalculationBillingRoundedResult(
    val employeeId:
    UUID,

    val clientId:
    UUID,

    val weekRangeStart:
    LocalDateTime,

    val weekRangeEnd:
    LocalDateTime,

    val roundingRule:
    ShiftHoursCalculationRoundingRule,

    val shifts:
    List<ShiftHoursCalculationBillingRoundedShiftResult>,
)