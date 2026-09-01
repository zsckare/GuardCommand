package com.modules.schedule.shift.hours_calculation

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/**
 * Resolves Shift Breaks into calculation-ready intervals.
 *
 * Internal calculation unit: SECOND.
 *
 * Payroll and Billing are processed independently because one Break Type
 * may have different financial treatments for each side.
 */
class ShiftHoursCalculationBreakProcessor {

    fun processPayroll(
        shift: ShiftHoursCalculationPayrollShift,
        interval: ShiftHoursCalculationTimeInterval,
    ): ShiftHoursCalculationBreakResult =
        process(
            input = shift.input,
            worked = shift.worked,
            interval = interval,
            side = ShiftHoursCalculationBreakSide.PAYROLL,
        )

    fun processBilling(
        shift: ShiftHoursCalculationBillingShift,
        interval: ShiftHoursCalculationTimeInterval,
    ): ShiftHoursCalculationBreakResult =
        process(
            input = shift.input,
            worked = shift.worked,
            interval = interval,
            side = ShiftHoursCalculationBreakSide.BILLING,
        )

    private fun process(
        input: ShiftHoursCalculationInput,
        worked: Boolean,
        interval: ShiftHoursCalculationTimeInterval,
        side: ShiftHoursCalculationBreakSide,
    ): ShiftHoursCalculationBreakResult {

        val positioned =
            mutableListOf<
                    ShiftHoursCalculationResolvedBreak
                    >()

        val unallocated =
            mutableListOf<
                    ShiftHoursCalculationUnallocatedBreak
                    >()

        for (
        breakInput in
        input.breaks
        ) {

            if (
                breakInput.durationMinutes <=
                0
            ) {
                continue
            }

            val treatment =
                resolveTreatment(
                    breakInput = breakInput,
                    side = side,
                )

            val durationSeconds =
                breakInput
                    .durationMinutes
                    .toLong() *
                        SECONDS_PER_MINUTE

            val position =
                resolveBreakPosition(
                    shift = input,
                    breakInput = breakInput,
                    worked = worked,
                )

            if (
                position == null
            ) {
                unallocated +=
                    ShiftHoursCalculationUnallocatedBreak(
                        breakId =
                            breakInput.breakId,

                        breakTypeId =
                            breakInput.breakTypeId,

                        durationSeconds =
                            durationSeconds,

                        treatment =
                            treatment,
                    )

                continue
            }

            val rawEnd =
                position
                    .startLocal
                    .plusSeconds(
                        durationSeconds
                    )

            /*
             * Payroll/Billing corrections can shorten the effective interval.
             *
             * Only the overlapping Break portion participates in this
             * calculation.
             */
            val clippedStart =
                maxOf(
                    interval.startLocal,
                    position.startLocal,
                )

            val clippedEnd =
                minOf(
                    interval.endLocal,
                    rawEnd,
                )

            if (
                clippedEnd <=
                clippedStart
            ) {
                continue
            }

            val clippedSeconds =
                Duration
                    .between(
                        clippedStart,
                        clippedEnd,
                    )
                    .seconds

            require(
                clippedSeconds >
                        0L
            ) {
                "Break '${breakInput.breakId}' produced a zero-length interval."
            }

            positioned +=
                ShiftHoursCalculationResolvedBreak(
                    breakId =
                        breakInput.breakId,

                    breakTypeId =
                        breakInput.breakTypeId,

                    startLocal =
                        clippedStart,

                    endLocal =
                        clippedEnd,

                    durationSeconds =
                        clippedSeconds,

                    treatment =
                        treatment,

                    positionSource =
                        position.source,
                )
        }

        val ordered =
            positioned
                .sortedWith(
                    compareBy<
                            ShiftHoursCalculationResolvedBreak
                            > {
                        it.startLocal
                    }.thenBy {
                        it.endLocal
                    }.thenBy {
                        it.breakId.toString()
                    }
                )

        validateNoOverlappingBreaks(
            breaks =
                ordered,
        )

        return ShiftHoursCalculationBreakResult(
            positionedBreaks =
                ordered,

            unallocatedBreaks =
                unallocated,
        )
    }

    /**
     * Break position priority:
     *
     * 1. Actual employee Break Clock In, when the Shift was worked.
     * 2. Scheduled Break start.
     * 3. Unallocated when neither is available.
     *
     * Break duration itself remains sourced from durationMinutes and is
     * converted once to seconds.
     */
    private fun resolveBreakPosition(
        shift: ShiftHoursCalculationInput,
        breakInput: ShiftHoursBreakInput,
        worked: Boolean,
    ): ShiftHoursCalculationBreakPosition? {

        if (
            worked &&
            breakInput.employeeClockInUtc !=
            null
        ) {
            return ShiftHoursCalculationBreakPosition(
                startLocal =
                    toLocalDateTime(
                        shift = shift,
                        instant =
                            breakInput
                                .employeeClockInUtc,
                    ),

                source =
                    ShiftHoursCalculationBreakPositionSource
                        .ACTUAL,
            )
        }

        if (
            breakInput.scheduledStartLocal !=
            null
        ) {
            return ShiftHoursCalculationBreakPosition(
                startLocal =
                    breakInput.scheduledStartLocal,

                source =
                    ShiftHoursCalculationBreakPositionSource
                        .SCHEDULED,
            )
        }

        return null
    }

    private fun toLocalDateTime(
        shift: ShiftHoursCalculationInput,
        instant: Instant,
    ): LocalDateTime {

        val timezone =
            shift.locationTimezone
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }
                ?: error(
                    "Shift '${shift.shiftId}' does not have a Location timezone."
                )

        val zoneId =
            try {
                ZoneId.of(
                    timezone
                )
            } catch (
                exception: Exception
            ) {
                throw IllegalStateException(
                    "Shift '${shift.shiftId}' has invalid Location timezone '$timezone'.",
                    exception,
                )
            }

        return instant
            .atZone(
                zoneId
            )
            .toLocalDateTime()
    }

    private fun resolveTreatment(
        breakInput: ShiftHoursBreakInput,
        side: ShiftHoursCalculationBreakSide,
    ): ShiftHoursCalculationBreakTreatment {

        val rawTreatment =
            when (side) {

                ShiftHoursCalculationBreakSide.PAYROLL ->
                    breakInput.payrollTreatment

                ShiftHoursCalculationBreakSide.BILLING ->
                    breakInput.billingTreatment
            }

        return when (
            rawTreatment
                .trim()
                .uppercase()
        ) {

            "NONE" ->
                ShiftHoursCalculationBreakTreatment
                    .NONE

            "BASE" ->
                ShiftHoursCalculationBreakTreatment
                    .BASE

            "WORK" ->
                ShiftHoursCalculationBreakTreatment
                    .WORK

            else ->
                error(
                    "Break '${breakInput.breakId}' has unsupported " +
                            "$side treatment '$rawTreatment'."
                )
        }
    }

    private fun validateNoOverlappingBreaks(
        breaks: List<ShiftHoursCalculationResolvedBreak>,
    ) {

        for (
        index in
        1 until breaks.size
        ) {

            val previous =
                breaks[index - 1]

            val current =
                breaks[index]

            require(
                current.startLocal >=
                        previous.endLocal
            ) {
                "Shift Hours Calculation contains overlapping Breaks " +
                        "'${previous.breakId}' and '${current.breakId}'."
            }
        }
    }

    private companion object {
        const val SECONDS_PER_MINUTE =
            60L
    }
}

data class ShiftHoursCalculationBreakResult(
    val positionedBreaks:
    List<ShiftHoursCalculationResolvedBreak>,

    val unallocatedBreaks:
    List<ShiftHoursCalculationUnallocatedBreak>,
) {

    val positionedSeconds: Long
        get() =
            positionedBreaks.sumOf {
                it.durationSeconds
            }

    val unallocatedSeconds: Long
        get() =
            unallocatedBreaks.sumOf {
                it.durationSeconds
            }
}

data class ShiftHoursCalculationResolvedBreak(
    val breakId: UUID,
    val breakTypeId: UUID,

    val startLocal: LocalDateTime,
    val endLocal: LocalDateTime,

    val durationSeconds: Long,

    val treatment:
    ShiftHoursCalculationBreakTreatment,

    val positionSource:
    ShiftHoursCalculationBreakPositionSource,
)

data class ShiftHoursCalculationUnallocatedBreak(
    val breakId: UUID,
    val breakTypeId: UUID,

    val durationSeconds: Long,

    val treatment:
    ShiftHoursCalculationBreakTreatment,
)

private data class ShiftHoursCalculationBreakPosition(
    val startLocal: LocalDateTime,

    val source:
    ShiftHoursCalculationBreakPositionSource,
)

enum class ShiftHoursCalculationBreakSide {
    PAYROLL,
    BILLING,
}

enum class ShiftHoursCalculationBreakTreatment {

    /**
     * Completely excluded.
     */
    NONE,

    /**
     * Included as Base/Regular but excluded from OT accumulation.
     */
    BASE,

    /**
     * Behaves as normal work.
     */
    WORK,
}

enum class ShiftHoursCalculationBreakPositionSource {
    ACTUAL,
    SCHEDULED,
}