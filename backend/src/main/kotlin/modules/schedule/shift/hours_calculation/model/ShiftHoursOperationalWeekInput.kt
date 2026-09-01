package com.modules.schedule.shift.hours_calculation.model

import java.time.Instant
import java.time.LocalDate

/**
 * Operational-week context resolved by PostgreSQL.
 *
 * Contexto de semana operacional resuelto por PostgreSQL.
 *
 * The calculation engine receives the real operational boundaries as
 * UTC Instants and must not reconstruct them from local dates or times.
 *
 * El motor de cálculo recibe las fronteras operacionales reales como
 * Instants UTC y no debe reconstruirlas a partir de fechas u horas
 * locales.
 */
data class ShiftHoursOperationalWeekInput(
    /**
     * Configured week-start day.
     *
     * Día configurado de inicio de semana.
     *
     * Retained as metadata/debugging context.
     *
     * Se conserva como metadata/contexto de debugging.
     */
    val startDay: String,

    /**
     * Calendar dates representing the operational week.
     *
     * Fechas de calendario que representan la semana operacional.
     *
     * These are informational values. Duration and segmentation must use
     * rangeStartUtc/rangeEndUtc.
     *
     * Estos valores son informativos. Duration y segmentation deben usar
     * rangeStartUtc/rangeEndUtc.
     */
    val startDate: LocalDate,
    val endDate: LocalDate,

    /**
     * Inclusive operational-week boundary in UTC.
     *
     * Frontera inclusiva de inicio de semana operacional en UTC.
     */
    val rangeStartUtc: Instant,

    /**
     * Exclusive operational-week boundary in UTC.
     *
     * Frontera exclusiva de fin de semana operacional en UTC.
     *
     * Operational week intervals follow [start, end).
     *
     * Los intervalos de semana operacional siguen [start, end).
     */
    val rangeEndUtc: Instant,
)