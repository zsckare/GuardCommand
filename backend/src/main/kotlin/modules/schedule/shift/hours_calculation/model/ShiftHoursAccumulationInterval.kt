package com.modules.schedule.shift.hours_calculation.model

import java.time.Duration
import java.time.Instant

/**
 * Effective timeline interval used by overtime calculation.
 *
 * Intervalo efectivo del timeline utilizado por el cálculo de overtime.
 */
data class ShiftHoursAccumulationInterval(
    val startUtc: Instant,
    val endUtc: Instant,
    val basis: ShiftHoursAccumulationBasis,
    val overtimeEligible: Boolean = true,
    val baseType: ShiftHoursType = ShiftHoursType.REGULAR,
) {
    init {
        require(endUtc > startUtc) { "Accumulation interval end must be after start." }
        if (overtimeEligible) {
            require(baseType == ShiftHoursType.REGULAR) {
                "Overtime-eligible intervals must begin as REGULAR."
            }
        }
    }

    val durationSeconds: Long
        get() = Duration.between(startUtc, endUtc).seconds

    fun toContribution(): ShiftHoursAccumulationContribution =
        ShiftHoursAccumulationContribution(
            basis = basis,
            seconds = durationSeconds,
        )
}
