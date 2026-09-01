package com.modules.schedule.shift.hours_calculation.breaks

import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Represents one Break positioned on the UTC calculation timeline.
 *
 * Representa un Break posicionado sobre el timeline de cálculo UTC.
 *
 * This model only describes WHERE the Break occurs.
 * It intentionally does not decide HOW Payroll or Billing should treat it.
 *
 * Este modelo solamente describe DÓNDE ocurre el Break.
 * Intencionalmente no decide CÓMO Payroll o Billing deben tratarlo.
 *
 * Break treatment is a separate concern because Payroll and Billing can
 * have different treatments for the same Break.
 *
 * El tratamiento del Break es una responsabilidad separada porque Payroll
 * y Billing pueden tener tratamientos diferentes para el mismo Break.
 */
data class ShiftHoursResolvedBreak(
    val breakId: UUID,
    val breakTypeId: UUID,

    val startUtc: Instant,
    val endUtc: Instant,
) {

    init {
        require(
            endUtc > startUtc
        ) {
            "Break end must be after Break start."
        }
    }

    /**
     * Exact Break duration in seconds.
     *
     * Duración exacta del Break en segundos.
     */
    val durationSeconds: Long
        get() =
            Duration
                .between(
                    startUtc,
                    endUtc,
                )
                .seconds
}