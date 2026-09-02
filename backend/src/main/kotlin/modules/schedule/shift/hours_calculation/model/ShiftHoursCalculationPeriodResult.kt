package com.modules.schedule.shift.hours_calculation.model

import java.time.Duration
import java.time.Instant

/**
 * Persistable calculation period produced directly by the engine.
 *
 * Período de cálculo persistible producido directamente por el motor.
 *
 * A period is identified by the PostgreSQL-resolved calculation-day and
 * operational-week starts. It never invents or reconstructs temporal
 * boundaries in Kotlin.
 *
 * Un período se identifica por los inicios de día de cálculo y semana
 * operacional resueltos por PostgreSQL. Nunca inventa ni reconstruye
 * fronteras temporales en Kotlin.
 */
data class ShiftHoursCalculationPeriodResult(
    val sequence: Int,
    val calculationDayStartUtc: Instant,
    val operationalWeekStartUtc: Instant,
    val startUtc: Instant,
    val endUtc: Instant,
    val segments: List<ShiftHoursSegment>,
    val dailyBefore: ShiftHoursAccumulationSnapshot,
    val dailyAfter: ShiftHoursAccumulationSnapshot,
    val weeklyBefore: ShiftHoursAccumulationSnapshot,
    val weeklyAfter: ShiftHoursAccumulationSnapshot,
) {
    init {
        require(sequence >= 0) { "Calculation period sequence cannot be negative." }
        require(endUtc > startUtc) { "Calculation period end must be after start." }
        require(segments.isNotEmpty()) { "Calculation period must contain at least one segment." }
        require(segments.all { it.start >= startUtc && it.end <= endUtc }) {
            "Calculation period segments must remain inside the period range."
        }
    }

    /**
     * Physical included duration of the period.
     *
     * Duración física incluida del período.
     */
    val durationSeconds: Long
        get() = segments.sumOf { it.durationSeconds }

    /**
     * Temporal envelope of the period. This can be greater than
     * durationSeconds when excluded breaks create gaps.
     *
     * Envolvente temporal del período. Puede ser mayor que durationSeconds
     * cuando breaks excluidos crean espacios.
     */
    val elapsedSeconds: Long
        get() = Duration.between(startUtc, endUtc).seconds
}
