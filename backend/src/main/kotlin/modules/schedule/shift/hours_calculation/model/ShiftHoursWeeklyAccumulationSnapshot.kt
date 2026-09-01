package com.modules.schedule.shift.hours_calculation.model

import java.time.Instant

/**
 * Accumulation snapshot for one operational-week slice.
 *
 * Snapshot de acumulación para una porción de semana operacional.
 */
data class ShiftHoursWeeklyAccumulationSnapshot(
    val operationalWeekStartUtc: Instant,
    val before: ShiftHoursAccumulationSnapshot,
    val after: ShiftHoursAccumulationSnapshot,
) {
    val contributedWorkedSeconds: Long
        get() = after.workedSeconds - before.workedSeconds

    val contributedProjectedSeconds: Long
        get() = after.projectedSeconds - before.projectedSeconds

    val contributedSeconds: Long
        get() = after.accumulatedSeconds - before.accumulatedSeconds

    init {
        require(contributedWorkedSeconds >= 0L)
        require(contributedProjectedSeconds >= 0L)
    }
}
