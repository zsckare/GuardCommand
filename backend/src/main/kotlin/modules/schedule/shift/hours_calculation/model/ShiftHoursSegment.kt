package com.modules.schedule.shift.hours_calculation.model

import java.time.Duration
import java.time.Instant

/**
 * Represents one classified temporal segment produced by Shift Hours
 * Calculation.
 *
 * Representa un segmento temporal clasificado producido por Shift Hours
 * Calculation.
 *
 * All boundaries are absolute UTC Instants.
 *
 * Todas las fronteras son Instants UTC absolutos.
 */
data class ShiftHoursSegment(
    val start: Instant,
    val end: Instant,
    val type: ShiftHoursType,
) {

    init {
        require(end > start) {
            "Shift Hours segment end must be after start."
        }
    }

    /**
     * Segment duration in seconds.
     *
     * Duración del segmento en segundos.
     *
     * Instant-to-Instant duration is used intentionally so DST and local
     * timezone transitions cannot alter the real elapsed duration.
     *
     * Se utiliza duración entre Instants intencionalmente para que DST y
     * las transiciones de timezone local no alteren la duración real.
     */
    val durationSeconds: Long
        get() =
            Duration.between(
                start,
                end,
            ).seconds

    /**
     * Segment duration represented as decimal hours.
     *
     * Duración del segmento representada como horas decimales.
     */
    val durationHours: Double
        get() =
            durationSeconds / SECONDS_PER_HOUR

    private companion object {
        const val SECONDS_PER_HOUR = 3600.0
    }
}