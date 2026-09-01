package com.modules.schedule.shift.hours_calculation.model

/**
 * Clasificación de un intervalo de tiempo dentro de un Shift.
 *
 * Por ahora solamente implementaremos:
 *
 * - REGULAR
 * - DAILY_OVERTIME
 * - DAILY_DOUBLE_OVERTIME
 *
 * Los demás tipos se agregan desde ahora porque serán utilizados
 * posteriormente por Weekly OT y Seventh Day.
 */
enum class ShiftHoursType {

    /**
     * Horas normales que todavía no alcanzan ningún threshold de OT.
     */
    REGULAR,

    /**
     * Horas que excedieron el threshold diario de Overtime.
     */
    DAILY_OVERTIME,

    /**
     * Horas que excedieron el threshold diario de Double Overtime.
     */
    DAILY_DOUBLE_OVERTIME,

    /**
     * Horas que excedieron el threshold semanal de Overtime.
     *
     * Todavía no se calcula en esta primera versión.
     */
    WEEKLY_OVERTIME,

    /**
     * Horas que excedieron el threshold semanal de Double Overtime.
     *
     * Todavía no se calcula en esta primera versión.
     */
    WEEKLY_DOUBLE_OVERTIME,

    /**
     * Overtime generado por Seventh Day.
     *
     * Todavía no se calcula en esta primera versión.
     */
    SEVENTH_DAY_OVERTIME,

    /**
     * Double Overtime generado por Seventh Day.
     *
     * Todavía no se calcula en esta primera versión.
     */
    SEVENTH_DAY_DOUBLE_OVERTIME,
}