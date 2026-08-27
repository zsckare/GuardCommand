// EmployeeAvailabilityException.kt
package com.modules.employeeavailability

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class EmployeeAvailabilityException(
    val id: UUID,
    val companyId: UUID,
    val employeeId: UUID,
    val date: LocalDate,

    /*
     * false = employee is unavailable
     * for the entire date.
     *
     * true = use start/end window.
     */
    val available: Boolean,

    val startTime:
    LocalTime?,

    val endTime:
    LocalTime?,

    val createdAt: Instant,
    val updatedAt: Instant,
)