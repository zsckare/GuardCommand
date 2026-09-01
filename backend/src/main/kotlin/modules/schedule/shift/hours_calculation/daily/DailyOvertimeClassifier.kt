package com.modules.schedule.shift.hours_calculation.daily

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Daily OT classifier for already-resolved effective intervals.
 *
 * Clasificador Daily OT para intervalos efectivos ya resueltos.
 */
class DailyOvertimeClassifier {

    fun classify(
        shift: ShiftHoursCalculationInput,
        intervals: List<ShiftHoursAccumulationInterval>,
        accumulatedSecondsBeforeShift: Long,
    ): ShiftHoursCalculationResult {
        require(accumulatedSecondsBeforeShift >= 0L)

        val rules = shift.overtimeRules
        val dailyOt =
            if (rules?.dailyOtActive == true) rules.dailyOtMinHours.toSeconds() else null
        val dailyDouble =
            if (rules?.dailyDoubleOtActive == true) rules.dailyDoubleOtMinHours.toSeconds() else null

        var accumulated = accumulatedSecondsBeforeShift
        val segments = mutableListOf<ShiftHoursSegment>()

        intervals.forEach { interval ->
            if (!interval.overtimeEligible) {
                segments += ShiftHoursSegment(
                    start = interval.startUtc,
                    end = interval.endUtc,
                    type = interval.baseType,
                    basis = interval.basis,
                    overtimeEligible = false,
                )
                return@forEach
            }

            var cursor = interval.startUtc
            var remaining = interval.durationSeconds

            while (remaining > 0L) {
                val type = resolveType(accumulated, dailyOt, dailyDouble)
                val next = listOfNotNull(dailyOt, dailyDouble)
                    .filter { it > accumulated }
                    .minOrNull()

                val seconds =
                    if (next == null) remaining
                    else minOf(remaining, next - accumulated)

                val end = cursor.plusSeconds(seconds)
                segments += ShiftHoursSegment(
                    start = cursor,
                    end = end,
                    type = type,
                    basis = interval.basis,
                    overtimeEligible = true,
                )

                cursor = end
                remaining -= seconds
                accumulated += seconds
            }
        }

        return ShiftHoursCalculationResult(
            shiftId = shift.shiftId,
            segments = mergeAdjacent(segments),
        )
    }

    private fun resolveType(
        accumulated: Long,
        overtime: Long?,
        doubleOvertime: Long?,
    ): ShiftHoursType {
        if (doubleOvertime != null && accumulated >= doubleOvertime) {
            return ShiftHoursType.DAILY_DOUBLE_OVERTIME
        }
        if (overtime != null && accumulated >= overtime) {
            return ShiftHoursType.DAILY_OVERTIME
        }
        return ShiftHoursType.REGULAR
    }

    private fun mergeAdjacent(input: List<ShiftHoursSegment>): List<ShiftHoursSegment> {
        if (input.isEmpty()) return input
        val output = mutableListOf<ShiftHoursSegment>()
        input.forEach { current ->
            val previous = output.lastOrNull()
            if (
                previous != null &&
                previous.end == current.start &&
                previous.type == current.type &&
                previous.classifications == current.classifications &&
                previous.basis == current.basis &&
                previous.overtimeEligible == current.overtimeEligible
            ) {
                output[output.lastIndex] = previous.copy(end = current.end)
            } else {
                output += current
            }
        }
        return output
    }

    private fun BigDecimal?.toSeconds(): Long? =
        this?.multiply(BigDecimal.valueOf(3600L))
            ?.setScale(0, RoundingMode.HALF_UP)
            ?.longValueExact()
}
