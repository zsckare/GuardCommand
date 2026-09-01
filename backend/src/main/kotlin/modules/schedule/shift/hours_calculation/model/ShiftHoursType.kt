package com.modules.schedule.shift.hours_calculation.model

/**
 * Classification applied to one calculated interval.
 *
 * Clasificación aplicada a un intervalo calculado.
 */
enum class ShiftHoursType {
    REGULAR,
    BASE,
    DAILY_OVERTIME,
    DAILY_DOUBLE_OVERTIME,
    WEEKLY_OVERTIME,
    WEEKLY_DOUBLE_OVERTIME,
    SEVENTH_DAY_OVERTIME,
    SEVENTH_DAY_DOUBLE_OVERTIME,
    HOLIDAY,
}
