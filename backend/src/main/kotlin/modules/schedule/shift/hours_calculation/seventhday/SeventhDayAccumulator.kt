package com.modules.schedule.shift.hours_calculation.seventhday

import java.time.Instant

/**
 * Tracks distinct calculation days inside one Employee operational week.
 *
 * Rastrea días de cálculo distintos dentro de una semana operacional del Employee.
 */
class SeventhDayAccumulator {
    private val accumulatedDayStartsUtc = linkedSetOf<Instant>()

    val accumulatedDayCount: Int
        get() = accumulatedDayStartsUtc.size

    fun isSeventhDay(dayStartUtc: Instant): Boolean {
        val existingIndex = accumulatedDayStartsUtc.indexOf(dayStartUtc)
        return if (existingIndex >= 0) {
            existingIndex >= 6
        } else {
            accumulatedDayCount >= 6
        }
    }

    fun add(dayStartUtc: Instant) {
        accumulatedDayStartsUtc += dayStartUtc
    }

    fun contains(dayStartUtc: Instant): Boolean =
        dayStartUtc in accumulatedDayStartsUtc
}
