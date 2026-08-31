package com.modules.attendance

import java.time.Instant
import java.util.UUID

/**
 * Immutable audit event describing one attendance state transition.
 *
 * effectiveAt is the attendance time that affects the Shift/payroll record.
 * recordedAt is when GuardCommand actually received or created the action.
 *
 * For normal Clock In / Clock Out both timestamps are identical. A historical
 * Confirm Shift intentionally has different values so the audit trail never
 * pretends that an administrator performed the action in the past.
 */
data class AttendanceEvent(
    val id: UUID,
    val companyId: UUID,
    val branchId: UUID,
    val shiftId: UUID,
    val employeeId: UUID,
    val action: AttendanceAction,
    val source: AttendanceActionSource,
    val performedByEmployeeId: UUID,
    val effectiveAt: Instant,
    val recordedAt: Instant,
    val createdAt: Instant,
)

enum class AttendanceAction {
    CLOCK_IN,
    CLOCK_OUT,
}

/**
 * Surface or workflow that initiated an attendance action.
 */
enum class AttendanceActionSource {
    MOBILE_APP,
    WEB_SCHEDULE,
    WEB_SCHEDULE_CONFIRMATION,
    WEB_LIVE_OPERATIONS,
    ADMIN_API,
}


/**
 * Attendance event enriched with the Employee who actually performed it.
 *
 * employeeId is the guard whose Shift attendance changed.
 * performedByEmployeeId is the authenticated Employee who executed the action.
 * They are normally the same for Mobile actions and may differ for Schedule
 * administrative actions.
 */
data class AttendanceEventDetails(
    val event: AttendanceEvent,
    val performedByEmployeeNumber: String?,
    val performedByName: String?,
)
