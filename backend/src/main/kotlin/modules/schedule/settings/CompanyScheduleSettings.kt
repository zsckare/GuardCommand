package com.modules.schedule.settings

import java.time.Instant
import java.time.LocalTime
import java.util.UUID

data class CompanyScheduleSettings(
    val id: UUID,
    val companyId: UUID,

    val weekStartDay: ScheduleWeekDay,
    val weekStartTime: LocalTime,

    val payrollSplitDay: Boolean,
    val billingSplitDay: Boolean,
    val useMilitaryTime: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class ScheduleWeekDay {
    MONDAY,
    TUESDAY,
    WEDNESDAY,
    THURSDAY,
    FRIDAY,
    SATURDAY,
    SUNDAY,
}