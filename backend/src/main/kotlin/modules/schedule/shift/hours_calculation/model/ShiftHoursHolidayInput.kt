package com.modules.schedule.shift.hours_calculation.model

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Holiday configuration with authoritative UTC boundaries resolved by PostgreSQL.
 *
 * Configuración Holiday con fronteras UTC autoritativas resueltas por PostgreSQL.
 */
data class ShiftHoursHolidayInput(
    val holidayId: UUID,
    val name: String,
    val date: LocalDate?,
    val year: Int?,
    val active: Boolean,
    val rateType: String?,
    val startUtc: Instant? = null,
    val endUtc: Instant? = null,
) {
    init {
        if (startUtc != null || endUtc != null) {
            require(startUtc != null && endUtc != null && endUtc > startUtc) {
                "Holiday UTC boundaries must either both be null or form a positive interval."
            }
        }
    }
}
