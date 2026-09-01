package com.modules.schedule.shift.hours_calculation.holiday

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursSegment
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursType
import java.time.Instant

/**
 * Adds Holiday as a non-destructive overlay classification.
 *
 * Agrega Holiday como una clasificación overlay no destructiva.
 *
 * Holiday is intentionally not used as OT precedence. It can coexist with
 * Daily/Weekly/Seventh classifications in both Pyramid and non-pyramid mode.
 *
 * Holiday intencionalmente no participa en la precedencia OT. Puede coexistir
 * con Daily/Weekly/Seventh tanto en Pyramid como en non-pyramid.
 */
class ShiftHoursHolidayClassifier {

    fun classify(
        shift: ShiftHoursCalculationInput,
        inputResult: ShiftHoursCalculationResult,
    ): ShiftHoursCalculationResult {
        val holidayRanges =
            shift.holidays
                .filter { it.active && it.startUtc != null && it.endUtc != null }
                .map { requireNotNull(it.startUtc) to requireNotNull(it.endUtc) }
                .sortedBy { it.first }

        if (holidayRanges.isEmpty()) return inputResult

        val output = inputResult.segments.flatMap { segment ->
            splitAndOverlay(segment, holidayRanges)
        }

        return inputResult.copy(segments = mergeAdjacent(output))
    }

    private fun splitAndOverlay(
        segment: ShiftHoursSegment,
        holidayRanges: List<Pair<Instant, Instant>>,
    ): List<ShiftHoursSegment> {
        val boundaries = holidayRanges
            .flatMap { listOf(it.first, it.second) }
            .filter { it > segment.start && it < segment.end }
            .distinct()
            .sorted()

        val points = listOf(segment.start) + boundaries + segment.end
        return points.zipWithNext { start, end ->
            val piece = segment.copy(start = start, end = end)
            val isHoliday = holidayRanges.any { range -> start < range.second && end > range.first }
            if (isHoliday) {
                piece.withClassification(
                    classification = ShiftHoursType.HOLIDAY,
                    makePrimary = false,
                )
            } else piece
        }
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
}
