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

    /*
     * Number of minutes after the scheduled start time
     * during which the employee may clock in without
     * being considered late.
     */
    val clockInGraceMinutes: Int,

    /*
     * Number of minutes after the scheduled end time
     * before a missing Clock Out exception is generated.
     */
    val clockOutGraceMinutes: Int,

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