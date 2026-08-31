package com.modules.attendance

import kotlinx.serialization.Serializable

/**
 * HTTP response for the Attendance audit trail of one Shift.
 */
@Serializable
data class ShiftAttendanceHistoryResponse(
    val shiftId: String,
    val events: List<ShiftAttendanceEventResponse>,
)

/**
 * One immutable Attendance action exposed to the Schedule UI.
 *
 * Timestamps are ISO-8601 strings to keep the HTTP contract consistent with
 * the rest of the Schedule API and avoid java.time serializers in DTOs.
 */
@Serializable
data class ShiftAttendanceEventResponse(
    val id: String,
    val action: String,
    val source: String,
    val employeeId: String,
    val performedByEmployeeId: String,
    val performedByEmployeeNumber: String?,
    val performedByName: String?,
    val effectiveAt: String,
    val recordedAt: String,
)

fun AttendanceEventDetails.toResponse(): ShiftAttendanceEventResponse =
    ShiftAttendanceEventResponse(
        id = event.id.toString(),
        action = event.action.name,
        source = event.source.name,
        employeeId = event.employeeId.toString(),
        performedByEmployeeId =
            event.performedByEmployeeId.toString(),
        performedByEmployeeNumber =
            performedByEmployeeNumber,
        performedByName = performedByName,
        effectiveAt = event.effectiveAt.toString(),
        recordedAt = event.recordedAt.toString(),
    )
