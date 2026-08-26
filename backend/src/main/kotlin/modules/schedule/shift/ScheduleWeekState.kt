package com.modules.schedule.week

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ScheduleWeekState(
    val id: UUID,

    val companyId: UUID,
    val branchId: UUID,

    val weekStart: LocalDate,

    val published: Boolean,

    val publishedAt: Instant?,
    val publishedByEmployeeId: UUID?,

    val createdAt: Instant,
    val updatedAt: Instant,
)