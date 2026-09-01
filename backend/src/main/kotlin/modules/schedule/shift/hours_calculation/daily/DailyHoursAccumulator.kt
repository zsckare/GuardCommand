package com.modules.schedule.shift.hours_calculation.daily

/**
 * Keeps track of the number of hours already accumulated during
 * a payroll day while a calculation batch is being processed.
 *
 * Mantiene el número de horas ya acumuladas durante un día de
 * nómina mientras se procesa un conjunto de cálculos.
 *
 * This object only lives during the current calculation execution.
 * Nothing is persisted here.
 *
 * Este objeto solamente vive durante la ejecución actual del cálculo.
 * Aquí no se persiste ningún dato.
 */
class DailyHoursAccumulator(
    initialSeconds: Long = 0L,
) {

    /**
     * Total number of seconds accumulated so far for the day.
     *
     * Número total de segundos acumulados hasta el momento para el día.
     */
    var accumulatedSeconds: Long =
        initialSeconds
        private set

    init {
        require(initialSeconds >= 0L) {
            "Initial accumulated seconds cannot be negative."
        }
    }

    /**
     * Adds classified Shift time to the daily accumulator.
     *
     * Agrega el tiempo clasificado del Shift al acumulador diario.
     */
    fun add(
        seconds: Long,
    ) {
        require(seconds >= 0L) {
            "Cannot add negative seconds to the daily accumulator."
        }

        accumulatedSeconds +=
            seconds
    }
}