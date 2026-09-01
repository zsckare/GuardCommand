package com.modules.schedule.shift.hours_calculation.seventhday

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Applies Seventh-Day premiums after Daily and Weekly classification.
 *
 * Aplica premiums Seventh-Day después de Daily y Weekly.
 */
class SeventhDayHoursClassifier {

    fun classify(
        shift: ShiftHoursCalculationInput,
        inputResult: ShiftHoursCalculationResult,
        context: SeventhDayContext,
        accumulatedSecondsBeforeShift: Long,
    ): ShiftHoursCalculationResult {
        if (!context.isSeventhDay) return inputResult

        val rules = shift.overtimeRules ?: return inputResult
        val overtime =
            if (rules.seventhDayOtActive) rules.seventhDayOtMinHours.toSeconds() else null
        val doubleOvertime =
            if (rules.seventhDayDoubleOtActive) rules.seventhDayDoubleOtMinHours.toSeconds() else null

        if (overtime == null && doubleOvertime == null) return inputResult

        var accumulated = accumulatedSecondsBeforeShift
        val output = mutableListOf<ShiftHoursSegment>()

        inputResult.segments.forEach { segment ->
            if (!segment.overtimeEligible) {
                output += segment
                return@forEach
            }

            var cursor = segment.start
            var remaining = segment.durationSeconds

            while (remaining > 0L) {
                val seventhType = resolveType(accumulated, overtime, doubleOvertime)
                val next = listOfNotNull(overtime, doubleOvertime)
                    .filter { it > accumulated }
                    .minOrNull()
                val seconds =
                    if (next == null) remaining
                    else minOf(remaining, next - accumulated)
                val end = cursor.plusSeconds(seconds)
                val piece = segment.copy(start = cursor, end = end)

                output += if (seventhType == null) {
                    piece
                } else if (rules.allowPyramidOt) {
                    piece.withClassification(
                        classification = seventhType,
                        makePrimary = true,
                    )
                } else {
                    piece.copy(
                        type = seventhType,
                        classifications = setOf(seventhType),
                    )
                }

                cursor = end
                remaining -= seconds
                accumulated += seconds
            }
        }

        return inputResult.copy(segments = mergeAdjacent(output))
    }

    private fun resolveType(
        accumulated: Long,
        overtime: Long?,
        doubleOvertime: Long?,
    ): ShiftHoursType? {
        if (doubleOvertime != null && accumulated >= doubleOvertime) {
            return ShiftHoursType.SEVENTH_DAY_DOUBLE_OVERTIME
        }
        if (overtime != null && accumulated >= overtime) {
            return ShiftHoursType.SEVENTH_DAY_OVERTIME
        }
        return null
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
