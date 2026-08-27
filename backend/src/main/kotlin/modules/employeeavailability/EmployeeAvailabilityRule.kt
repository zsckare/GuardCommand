// EmployeeAvailabilityRule.kt
package com.modules.employeeavailability

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.util.UUID

data class EmployeeAvailabilityRule(
    val id: UUID,
    val companyId: UUID,
    val employeeId: UUID,
    val dayOfWeek: DayOfWeek,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val createdAt: Instant,
    val updatedAt: Instant,
)