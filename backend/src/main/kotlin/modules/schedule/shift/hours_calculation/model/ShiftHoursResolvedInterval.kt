package com.modules.schedule.shift.hours_calculation.model

import java.time.Duration
import java.time.LocalDateTime

/**
 * Represents the effective interval that participates in Shift Hours
 * Calculation.
 *
 * Representa el intervalo efectivo que participa en Shift Hours
 * Calculation.
 *
 * The interval can come from actual payroll clocks or from scheduled
 * time depending on the Shift state.
 *
 * El intervalo puede provenir de clocks reales de payroll o del
 * horario programado dependiendo del estado del Shift.
 */
data class ShiftHoursResolvedInterval(
    val start: LocalDateTime,
    val end: LocalDateTime,
    val basis: ShiftHoursTimeBasis,
) {

    init {
        require(
            end > start
        ) {
            "Shift Hours resolved interval end must be after start."
        }
    }

    /**
     * Complete interval duration in seconds.
     *
     * Duración completa del intervalo en segundos.
     */
    val durationSeconds: Long
        get() =
            Duration
                .between(
                    start,
                    end,
                )
                .seconds
}