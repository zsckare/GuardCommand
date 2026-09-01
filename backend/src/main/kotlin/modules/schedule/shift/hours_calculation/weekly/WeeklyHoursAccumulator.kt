package com.modules.schedule.shift.hours_calculation.weekly

/**
 * Keeps track of the number of hours already accumulated during
 * an operational work week.
 *
 * Mantiene el número de horas ya acumuladas durante una semana
 * operacional de trabajo.
 *
 * This accumulator exists only during the current calculation batch.
 *
 * Este acumulador existe solamente durante el lote de cálculo actual.
 */
class WeeklyHoursAccumulator(
    initialSeconds: Long = 0L,
) {

    /**
     * Total number of seconds accumulated so far during the week.
     *
     * Número total de segundos acumulados hasta el momento durante
     * la semana.
     */
    var accumulatedSeconds: Long =
        initialSeconds
        private set

    init {
        require(initialSeconds >= 0L) {
            "Initial accumulated weekly seconds cannot be negative."
        }
    }

    /**
     * Adds Shift time to the weekly accumulator.
     *
     * Agrega tiempo del Shift al acumulador semanal.
     */
    fun add(
        seconds: Long,
    ) {
        require(seconds >= 0L) {
            "Cannot add negative seconds to the weekly accumulator."
        }

        accumulatedSeconds +=
            seconds
    }
}