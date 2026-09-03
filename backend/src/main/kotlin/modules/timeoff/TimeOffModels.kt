package com.modules.timeoff

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

enum class TimeOffStatus {
    PENDING,
    APPROVED,
    DENIED,
    CANCELLED,
}

enum class TimeOffType {
    VACATION,
    SICK,
    PERSONAL,
    UNPAID,
    OTHER,
}

data class TimeOffRequestRecord(
    val id: UUID,
    val companyId: UUID,
    val employeeId: UUID,
    val employeeNumber: String,
    val employeeFirstName: String,
    val employeeLastName: String,
    val type: TimeOffType,
    val startAt: Instant,
    val endAt: Instant,
    val status: TimeOffStatus,
    val reason: String?,
    val reviewNote: String?,
    val createdBy: UUID,
    val reviewedBy: UUID?,
    val reviewedAt: Instant?,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class TimeOffShiftConflict(
    val shiftId: UUID,
    val branchId: UUID,
    val branchName: String,
    val clientName: String,
    val locationName: String,
    val siteName: String?,
    val timezone: String,
    val startAt: Instant,
    val endAt: Instant,
)

@Serializable
data class CreateTimeOffRequest(
    val employeeId: String? = null,
    val typeCode: String,
    val startAt: String,
    val endAt: String,
    val reason: String? = null,
)

@Serializable
data class UpdateTimeOffRequest(
    val typeCode: String,
    val startAt: String,
    val endAt: String,
    val reason: String? = null,
    val expectedVersion: Long,
)

@Serializable
data class ReviewTimeOffRequest(
    val note: String? = null,
    val expectedVersion: Long,
)

@Serializable
data class CancelTimeOffRequest(
    val note: String? = null,
    val expectedVersion: Long,
)

@Serializable
data class TimeOffShiftConflictResponse(
    val shiftId: String,
    val branchId: String,
    val branchName: String,
    val clientName: String,
    val locationName: String,
    val siteName: String?,
    val timezone: String,
    val startAt: String,
    val endAt: String,
)

@Serializable
data class TimeOffResponse(
    val id: String,
    val employeeId: String,
    val employeeNumber: String,
    val employeeName: String,
    val typeCode: String,
    val startAt: String,
    val endAt: String,
    val status: String,
    val reason: String?,
    val reviewNote: String?,
    val reviewedBy: String?,
    val reviewedAt: String?,
    val version: Long,
    val createdAt: String,
    val updatedAt: String,
    val conflicts: List<TimeOffShiftConflictResponse>,
)

fun TimeOffRequestRecord.toResponse(
    conflicts: List<TimeOffShiftConflict>,
): TimeOffResponse =
    TimeOffResponse(
        id = id.toString(),
        employeeId = employeeId.toString(),
        employeeNumber = employeeNumber,
        employeeName = "$employeeFirstName $employeeLastName".trim(),
        typeCode = type.name,
        startAt = startAt.toString(),
        endAt = endAt.toString(),
        status = status.name,
        reason = reason,
        reviewNote = reviewNote,
        reviewedBy = reviewedBy?.toString(),
        reviewedAt = reviewedAt?.toString(),
        version = version,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
        conflicts = conflicts.map {
            TimeOffShiftConflictResponse(
                shiftId = it.shiftId.toString(),
                branchId = it.branchId.toString(),
                branchName = it.branchName,
                clientName = it.clientName,
                locationName = it.locationName,
                siteName = it.siteName,
                timezone = it.timezone,
                startAt = it.startAt.toString(),
                endAt = it.endAt.toString(),
            )
        },
    )
