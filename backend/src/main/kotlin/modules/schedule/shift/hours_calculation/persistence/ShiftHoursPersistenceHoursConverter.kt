package com.modules.schedule.shift.hours_calculation.persistence

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Converts the engine's exact second-based values into decimal hours only at
 * the persistence boundary.
 *
 * Convierte los valores exactos en segundos del motor a horas decimales
 * únicamente en la frontera de persistencia.
 */
object ShiftHoursPersistenceHoursConverter {

    private const val SCALE = 4
    private val SECONDS_PER_HOUR = BigDecimal.valueOf(3600L)

    fun fromSeconds(seconds: Long): BigDecimal {
        require(seconds >= 0L) {
            "Shift Hours persistence cannot convert negative seconds."
        }

        return BigDecimal.valueOf(seconds)
            .divide(
                SECONDS_PER_HOUR,
                SCALE,
                RoundingMode.HALF_UP,
            )
    }
}
