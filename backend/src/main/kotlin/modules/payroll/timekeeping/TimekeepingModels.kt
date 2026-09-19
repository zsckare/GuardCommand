package com.modules.payroll.timekeeping

import kotlinx.serialization.Serializable

/**
 * Payroll review state for one Shift.
 */
@Serializable
enum class TimekeepingReviewStatus {
    MISSING_ATTENDANCE,
    PAYROLL_PENDING,
    READY,
    ADJUSTED,
}

/**
 * Billing review state is independent from Payroll.
 *
 * Billing can still be pending even when Payroll is already ready.
 */
@Serializable
enum class TimekeepingBillingStatus {
    PENDING,
    READY,
    ADJUSTED,
}

@Serializable
data class TimekeepingException(
    val code: String,
    val label: String,
    val severity: String,
    val blocksPayroll: Boolean,
    val blocksBilling: Boolean,
)

@Serializable
data class TimekeepingShiftRow(
    val shiftId: String,
    val version: Long,
    val branchId: String,

    val employeeId: String,
    val employeeNumber: String,
    val employeeName: String,

    val clientId: String,
    val clientName: String,

    val locationId: String,
    val locationName: String,
    val locationTimeZone: String?,

    val scheduledStartLocalDateTime: String,
    val scheduledEndLocalDateTime: String,
    val scheduledMinutes: Long,

    val actualClockInUtc: String?,
    val actualClockOutUtc: String?,
    val actualMinutes: Long?,

    val payrollClockInUtc: String?,
    val payrollClockOutUtc: String?,
    val payrollMinutes: Long?,

    val clockInAdjustmentMinutes: Long?,
    val clockOutAdjustmentMinutes: Long?,
    val payrollVsActualMinutes: Long?,

    val billingClockInUtc: String?,
    val billingClockOutUtc: String?,
    val billingMinutes: Long?,

    val billingClockInAdjustmentMinutes: Long?,
    val billingClockOutAdjustmentMinutes: Long?,
    val billingVsActualMinutes: Long?,

    val reviewStatus: TimekeepingReviewStatus,
    val billingStatus: TimekeepingBillingStatus,

    /**
     * Structured operational exceptions for supervisor review.
     *
     * These are derived from Attendance/Payroll/Billing timestamps and are not
     * persisted independently, so the queue always reflects current Shift data.
     */
    val exceptions: List<TimekeepingException> = emptyList(),
)

@Serializable
data class TimekeepingSummary(
    val shifts: Int,
    val scheduledMinutes: Long,
    val actualMinutes: Long,
    val payrollMinutes: Long,
    val billingMinutes: Long,

    val missingAttendance: Int,
    val payrollPending: Int,
    val adjusted: Int,

    val billingPending: Int,
    val billingAdjusted: Int,

    val exceptionShifts: Int,
    val blockingPayrollExceptions: Int,
    val blockingBillingExceptions: Int,
)

@Serializable
data class TimekeepingResponse(
    val from: String,
    val to: String,
    val branchId: String?,
    val generatedAtUtc: String,
    val summary: TimekeepingSummary,
    val shifts: List<TimekeepingShiftRow>,
)

/**
 * Corrects the complete Payroll clock pair.
 *
 * expectedVersion protects the Shift from accidental concurrent overwrite.
 */
@Serializable
data class CorrectPayrollTimeRequest(
    val expectedVersion: Long,
    val payrollClockInUtc: String,
    val payrollClockOutUtc: String,
    val reason: String,
)

/**
 * Corrects the complete Billing clock pair.
 */
@Serializable
data class CorrectBillingTimeRequest(
    val expectedVersion: Long,
    val billingClockInUtc: String,
    val billingClockOutUtc: String,
    val reason: String,
)

@Serializable
data class PayrollTimeCorrectionResponse(
    val id: String,
    val shiftId: String,
    val employeeId: String,

    val previousPayrollClockInUtc: String?,
    val previousPayrollClockOutUtc: String?,

    val newPayrollClockInUtc: String,
    val newPayrollClockOutUtc: String,

    val reason: String,
    val performedByEmployeeId: String,
    val recordedAtUtc: String,
    val shiftVersion: Long,
)

@Serializable
data class BillingTimeCorrectionResponse(
    val id: String,
    val shiftId: String,
    val employeeId: String,

    val previousBillingClockInUtc: String?,
    val previousBillingClockOutUtc: String?,

    val newBillingClockInUtc: String,
    val newBillingClockOutUtc: String,

    val reason: String,
    val performedByEmployeeId: String,
    val recordedAtUtc: String,
    val shiftVersion: Long,
)

@Serializable
data class TimekeepingReviewRequest(val note: String? = null)

@Serializable
data class TimekeepingReopenRequest(val reason: String)

@Serializable
data class TimekeepingShiftReviewResponse(
    val shiftId: String,
    val status: String,
    val reviewedByEmployeeId: String?,
    val reviewedAtUtc: String?,
    val note: String?,
)

@Serializable
data class TimekeepingPeriodLockRequest(
    val from: String,
    val to: String,
    val branchId: String? = null,
    val reason: String,
)

@Serializable
data class TimekeepingPeriodLockResponse(
    val id: String,
    val branchId: String?,
    val from: String,
    val to: String,
    val reason: String,
    val lockedByEmployeeId: String,
    val lockedAtUtc: String,
)

@Serializable
data class TimekeepingDashboardResponse(
    val from: String,
    val to: String,
    val totalShifts: Int,
    val missingPunches: Int,
    val pendingReview: Int,
    val approved: Int,
    val adjusted: Int,
    val blockingExceptions: Int,
    val activeLocks: Int,
)
