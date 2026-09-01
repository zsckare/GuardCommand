package com.modules.schedule.shift.hours_calculation.model

/**
 * Represents one contribution to overtime accumulation.
 *
 * Representa una contribución a la acumulación de overtime.
 *
 * A calculation interval may contribute worked time, projected time,
 * or eventually a combination of both through multiple contributions.
 *
 * Un intervalo de cálculo puede contribuir tiempo worked, tiempo
 * projected o eventualmente una combinación de ambos mediante
 * múltiples contribuciones.
 */
data class ShiftHoursAccumulationContribution(
    val basis: ShiftHoursAccumulationBasis,
    val seconds: Long,
) {

    init {
        require(
            seconds >= 0L
        ) {
            "Accumulation contribution seconds cannot be negative."
        }
    }
}