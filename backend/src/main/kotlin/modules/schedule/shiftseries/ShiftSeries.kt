package com.modules.schedule.shiftseries

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class ShiftSeries(
    val id: UUID,

    val companyId: UUID,
    val branchId: UUID,
    val clientId: UUID,
    val locationId: UUID,
    val siteId: UUID?,
    val employeeId: UUID?,

    val startDate: LocalDate,
    val endDate: LocalDate,

    val startTime: LocalTime,
    val endTime: LocalTime,

    val daysOfWeek: Set<DayOfWeek>,

    val billableOt: Boolean,
    val billableOnly: Boolean,

    val notes: String?,

    val status: ShiftSeriesStatus,

    val createdByEmployeeId: UUID,
    val updatedByEmployeeId: UUID,

    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class ShiftSeriesStatus {
    ACTIVE,
    ENDED,
    CANCELLED,
}
