package com.modules.schedule.shift.hours_calculation.model

import java.time.Duration
import java.time.Instant

/**
 * Represents one time interval that contributes to overtime
 * accumulation using a specific accumulation basis.
 *
 * Representa un intervalo de tiempo que contribuye a la acumulación
 * de overtime utilizando un basis de acumulación específico.
 *
 * The interval keeps its temporal boundaries because future calculation
 * stages may need to split it because of overtime thresholds, breaks,
 * day boundaries, or other calculation rules.
 *
 * El intervalo conserva sus fronteras temporales porque futuras etapas
 * de cálculo pueden necesitar dividirlo por thresholds de overtime,
 * breaks, fronteras de día u otras reglas de cálculo.
 */
data class ShiftHoursAccumulationInterval(
    val startUtc: Instant,
    val endUtc: Instant,
    val basis: ShiftHoursAccumulationBasis,
) {

    init {
        require(
            endUtc > startUtc
        ) {
            "Accumulation interval end must be after start."
        }
    }

    /**
     * Duration of this accumulation interval in seconds.
     *
     * Duración de este intervalo de acumulación en segundos.
     */
    val durationSeconds: Long
        get() =
            Duration
                .between(
                    startUtc,
                    endUtc,
                )
                .seconds

    /**
     * Converts this temporal interval into an accumulator contribution.
     *
     * Convierte este intervalo temporal en una contribución para el
     * acumulador.
     */
    fun toContribution():
            ShiftHoursAccumulationContribution =
        ShiftHoursAccumulationContribution(
            basis =
                basis,
            seconds =
                durationSeconds,
        )
}