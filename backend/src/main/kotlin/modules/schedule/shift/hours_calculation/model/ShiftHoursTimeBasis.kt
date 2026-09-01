package com.modules.schedule.shift.hours_calculation.model

/**
 * Identifies which source of time is being used to calculate the
 * effective hours of a Shift.
 *
 * Identifica qué fuente de tiempo se está utilizando para calcular
 * las horas efectivas de un Shift.
 */
enum class ShiftHoursTimeBasis {

    /**
     * Actual payroll time already recorded for the Shift.
     *
     * Tiempo real de payroll ya registrado para el Shift.
     */
    WORKED,

    /**
     * Scheduled time used as a projection when actual payroll time is
     * not yet available.
     *
     * Tiempo programado utilizado como proyección cuando todavía no
     * existe tiempo real de payroll.
     */
    PROJECTED,
}