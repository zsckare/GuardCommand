package com.modules.schedule.shift.hours_calculation.seventhday

/**
 * Seventh-Day position for the current calculation day.
 *
 * Posición Seventh-Day para el día de cálculo actual.
 */
data class SeventhDayContext(
    val accumulatedDayCountBefore: Int,
    val isSeventhDay: Boolean,
) {
    init {
        require(accumulatedDayCountBefore >= 0)
    }
}
