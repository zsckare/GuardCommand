package com.modules.schedule.shift.hours_calculation.timeline

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursAccumulationInterval
import java.time.Instant

/**
 * Smallest calculation scope that never crosses a calculation-day or
 * operational-week boundary.
 *
 * Scope mínimo de cálculo que nunca cruza una frontera de día de cálculo
 * ni de semana operacional.
 */
data class ShiftHoursCalculationSlice(
    val calculationDayStartUtc: Instant,
    val operationalWeekStartUtc: Instant,
    val intervals: List<ShiftHoursAccumulationInterval>,
) {
    init {
        require(intervals.isNotEmpty())
    }
}
