package com.modules.schedule.shift.hours_calculation.seventhday

/**
 * Contains Seventh Day information for the Shift currently being
 * calculated.
 *
 * Contiene la información de Seventh Day para el Shift que se está
 * calculando actualmente.
 *
 * This model does not perform overtime classification. It only
 * describes the employee's day position inside the operational week.
 *
 * Este modelo no realiza clasificación de overtime. Solamente describe
 * la posición del día del empleado dentro de la semana operacional.
 */
data class SeventhDayContext(
    /**
     * Number of distinct accumulated days before the current
     * calculation day.
     *
     * Número de días distintos acumulados antes del día de cálculo
     * actual.
     */
    val accumulatedDayCountBefore: Int,

    /**
     * Indicates whether the current calculation day is the employee's
     * seventh accumulated day inside the operational week.
     *
     * Indica si el día de cálculo actual es el séptimo día acumulado del
     * empleado dentro de la semana operacional.
     */
    val isSeventhDay: Boolean,
)