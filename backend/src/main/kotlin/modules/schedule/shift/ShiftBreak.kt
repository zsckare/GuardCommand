package com.modules.schedule.shift

import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

data class ShiftBreak(
    val id: UUID,

    val shiftId: UUID,
    val breakTypeId: UUID,

    /*
     * Optional scheduled local time.
     *
     * A break may only have a duration.
     */
    val startLocalDateTime:
    LocalDateTime?,

    val endLocalDateTime:
    LocalDateTime?,

    val durationMinutes: Int,

    val createdAt: Instant,
    val updatedAt: Instant,
)