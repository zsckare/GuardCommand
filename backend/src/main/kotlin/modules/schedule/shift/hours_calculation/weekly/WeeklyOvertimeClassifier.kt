package com.modules.schedule.shift.hours_calculation.weekly

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Weekly OT classifier. Supports both non-pyramid and Pyramid modes.
 *
 * Clasificador Weekly OT. Soporta modos non-pyramid y Pyramid.
 */
class WeeklyOvertimeClassifier {

    fun classify(
        shift: ShiftHoursCalculationInput,
        dailyResult: ShiftHoursCalculationResult,
        accumulatedSecondsBeforeShift: Long,
    ): ShiftHoursCalculationResult {
        require(accumulatedSecondsBeforeShift >= 0L)

        val rules = shift.overtimeRules ?: return dailyResult
        val weeklyOt =
            if (rules.weeklyOtActive) rules.weeklyOtMinHours.toSeconds() else null
        val weeklyDouble =
            if (rules.weeklyDoubleOtActive) rules.weeklyDoubleOtMinHours.toSeconds() else null

        if (weeklyOt == null && weeklyDouble == null) return dailyResult

        var accumulated = accumulatedSecondsBeforeShift
        val output = mutableListOf<ShiftHoursSegment>()

        dailyResult.segments.forEach { segment ->
            if (!segment.overtimeEligible) {
                output += segment
                return@forEach
            }

            var cursor = segment.start
            var remaining = segment.durationSeconds

            while (remaining > 0L) {
                val weeklyType = resolveType(accumulated, weeklyOt, weeklyDouble)
                val next = listOfNotNull(weeklyOt, weeklyDouble)
                    .filter { it > accumulated }
                    .minOrNull()
                val seconds =
                    if (next == null) remaining
                    else minOf(remaining, next - accumulated)
                val end = cursor.plusSeconds(seconds)

                val piece = segment.copy(start = cursor, end = end)
                output += applyWeekly(
                    piece = piece,
                    weeklyType = weeklyType,
                    pyramid = rules.allowPyramidOt,
                )

                cursor = end
                remaining -= seconds
                accumulated += seconds
            }
        }

        return dailyResult.copy(segments = mergeAdjacent(output))
    }

    private fun applyWeekly(
        piece: ShiftHoursSegment,
        weeklyType: ShiftHoursType?,
        pyramid: Boolean,
    ): ShiftHoursSegment {
        if (weeklyType == null) return piece

        if (pyramid) {
            return piece.withClassification(
                classification = weeklyType,
                makePrimary = primaryRank(weeklyType) > primaryRank(piece.type),
            )
        }

        // Daily/Seventh style premiums keep precedence in non-pyramid mode.
        // Los premiums Daily/Seventh conservan precedencia en non-pyramid.
        return if (piece.type == ShiftHoursType.REGULAR) {
            piece.copy(
                type = weeklyType,
                classifications = setOf(weeklyType),
            )
        } else {
            piece
        }
    }

    private fun resolveType(
        accumulated: Long,
        overtime: Long?,
        doubleOvertime: Long?,
    ): ShiftHoursType? {
        if (doubleOvertime != null && accumulated >= doubleOvertime) {
            return ShiftHoursType.WEEKLY_DOUBLE_OVERTIME
        }
        if (overtime != null && accumulated >= overtime) {
            return ShiftHoursType.WEEKLY_OVERTIME
        }
        return null
    }

    private fun primaryRank(type: ShiftHoursType): Int =
        when (type) {
            ShiftHoursType.SEVENTH_DAY_DOUBLE_OVERTIME -> 70
            ShiftHoursType.DAILY_DOUBLE_OVERTIME -> 60
            ShiftHoursType.WEEKLY_DOUBLE_OVERTIME -> 50
            ShiftHoursType.SEVENTH_DAY_OVERTIME -> 40
            ShiftHoursType.DAILY_OVERTIME -> 30
            ShiftHoursType.WEEKLY_OVERTIME -> 20
            ShiftHoursType.REGULAR -> 10
            ShiftHoursType.BASE -> 5
            ShiftHoursType.HOLIDAY -> 0
        }

    private fun mergeAdjacent(input: List<ShiftHoursSegment>): List<ShiftHoursSegment> {
        if (input.isEmpty()) return input
        val output = mutableListOf<ShiftHoursSegment>()
        input.forEach { current ->
            val previous = output.lastOrNull()
            if (
                previous != null && previous.end == current.start &&
                previous.type == current.type &&
                previous.classifications == current.classifications &&
                previous.basis == current.basis &&
                previous.overtimeEligible == current.overtimeEligible
            ) {
                output[output.lastIndex] = previous.copy(end = current.end)
            } else output += current
        }
        return output
    }

    private fun BigDecimal?.toSeconds(): Long? =
        this?.multiply(BigDecimal.valueOf(3600L))
            ?.setScale(0, RoundingMode.HALF_UP)
            ?.longValueExact()
}
