package com.modules.schedule.shift

import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

data class Shift(
    val id: UUID,

    val companyId: UUID,
    val branchId: UUID,
    val clientId: UUID,
    val locationId: UUID,
    val siteId: UUID?,
    val employeeId: UUID?,

    val shiftSeriesId: UUID?,

    /*
     * Scheduled time in the Location's
     * local timezone.
     */
    val startLocalDateTime: LocalDateTime,
    val endLocalDateTime: LocalDateTime,

    /*
     * Actual employee clocks.
     */
    val employeeClockInUtc: Instant?,
    val employeeClockOutUtc: Instant?,

    /*
     * Payroll clocks.
     */
    val payrollClockInUtc: Instant?,
    val payrollClockOutUtc: Instant?,

    /*
     * Billing clocks.
     */
    val billingClockInUtc: Instant?,
    val billingClockOutUtc: Instant?,

    /*
     * Billing behavior flags.
     */
    val billableOt: Boolean,
    val billableOnly: Boolean,

    val publicationStatus:
    ShiftPublicationStatus,

    val lifecycleStatus:
    ShiftLifecycleStatus,

    val notes: String?,

    /*
     * Optimistic concurrency version.
     */
    val version: Long,

    val createdByEmployeeId: UUID,
    val updatedByEmployeeId: UUID,

    val publishedByEmployeeId: UUID?,
    val publishedAt: Instant?,

    /*
     * Employee acknowledgement of one exact Shift revision.
     */
    val employeeConfirmedAt: Instant?,
    val employeeConfirmedVersion: Long?,

    val cancelledAt: Instant?,

    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class ShiftPublicationStatus {
    DRAFT,
    PUBLISHED,
}

enum class ShiftLifecycleStatus {
    ACTIVE,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
}