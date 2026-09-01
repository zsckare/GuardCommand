package com.modules.schedule.shift.hours_calculation.model

import java.time.Duration
import java.time.Instant

/**
 * One non-overlapping temporal segment produced by the engine.
 *
 * Un segmento temporal no superpuesto producido por el motor.
 *
 * `type` remains the primary classification for compatibility with the
 * existing logger/UI. `classifications` allows Pyramid OT and Holiday
 * overlays to coexist on the same elapsed time.
 *
 * `type` permanece como clasificación primaria por compatibilidad con el
 * logger/UI existente. `classifications` permite que Pyramid OT y Holiday
 * coexistan sobre el mismo tiempo transcurrido.
 */
data class ShiftHoursSegment(
    val start: Instant,
    val end: Instant,
    val type: ShiftHoursType,
    val classifications: Set<ShiftHoursType> = setOf(type),
    val basis: ShiftHoursAccumulationBasis = ShiftHoursAccumulationBasis.PROJECTED,
    val overtimeEligible: Boolean = true,
) {
    init {
        require(end > start) { "Shift Hours segment end must be after start." }
        require(classifications.isNotEmpty()) { "Shift Hours segment classifications cannot be empty." }
        require(type in classifications) { "Primary Shift Hours type must exist in classifications." }
    }

    val durationSeconds: Long
        get() = Duration.between(start, end).seconds

    val durationHours: Double
        get() = durationSeconds / 3600.0

    fun withClassification(
        classification: ShiftHoursType,
        makePrimary: Boolean,
    ): ShiftHoursSegment {
        val updated = classifications + classification
        return copy(
            type = if (makePrimary) classification else type,
            classifications = updated,
        )
    }
}
