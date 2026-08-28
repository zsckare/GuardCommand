package com.modules.schedule.shiftseries

import com.modules.schedule.shift.CreateShiftBreakRequest
import com.modules.schedule.shift.ShiftDetails
import com.modules.schedule.shift.ShiftResponse
import com.modules.schedule.shift.toResponse
import kotlinx.serialization.Serializable

@Serializable
data class CreateShiftSeriesRequest(
    val branchId: String,
    val clientId: String,
    val locationId: String,
    val siteId: String? = null,
    val employeeId: String? = null,

    val startDate: String,
    val endDate: String,

    val startTime: String,
    val endTime: String,

    val daysOfWeek:
    List<String>,

    val billableOt: Boolean = false,
    val billableOnly: Boolean = false,

    val notes: String? = null,

    val breaks:
    List<CreateShiftSeriesBreakRequest> =
        emptyList(),

    /*
     * false:
     * reject creation when an Employee occurrence
     * has an availability or schedule warning.
     *
     * true:
     * create anyway after the user confirms the
     * warnings returned by /preview.
     */
    val allowWarnings: Boolean = false,
)

@Serializable
data class CreateShiftSeriesBreakRequest(
    val breakTypeId: String,
    val startTime: String,
    val durationMinutes: Int,
)

@Serializable
data class ShiftSeriesOccurrenceWarningResponse(
    val date: String,
    val startLocalDateTime: String,
    val endLocalDateTime: String,

    val unavailable: Boolean,

    val scheduleConflict: Boolean,
    val conflictingShiftId: String? = null,
)

@Serializable
data class ShiftSeriesPreviewResponse(
    val occurrenceCount: Int,
    val warnings:
    List<ShiftSeriesOccurrenceWarningResponse>,
)

@Serializable
data class ShiftSeriesResponse(
    val id: String,

    val companyId: String,
    val branchId: String,
    val clientId: String,
    val locationId: String,
    val siteId: String?,
    val employeeId: String?,

    val startDate: String,
    val endDate: String,

    val startTime: String,
    val endTime: String,

    val daysOfWeek:
    List<String>,

    val billableOt: Boolean,
    val billableOnly: Boolean,

    val notes: String?,
    val status: String,

    val createdByEmployeeId: String,
    val updatedByEmployeeId: String,

    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class CreateShiftSeriesResponse(
    val series:
    ShiftSeriesResponse,

    val occurrenceCount: Int,

    val shifts:
    List<ShiftResponse>,

    val warnings:
    List<ShiftSeriesOccurrenceWarningResponse>,
)

fun ShiftSeries.toResponse() =
    ShiftSeriesResponse(
        id = id.toString(),
        companyId = companyId.toString(),
        branchId = branchId.toString(),
        clientId = clientId.toString(),
        locationId = locationId.toString(),
        siteId = siteId?.toString(),
        employeeId = employeeId?.toString(),
        startDate = startDate.toString(),
        endDate = endDate.toString(),
        startTime = startTime.toString(),
        endTime = endTime.toString(),
        daysOfWeek =
            daysOfWeek
                .sortedBy {
                    it.value
                }
                .map {
                    it.name
                },
        billableOt = billableOt,
        billableOnly = billableOnly,
        notes = notes,
        status = status.name,
        createdByEmployeeId =
            createdByEmployeeId.toString(),
        updatedByEmployeeId =
            updatedByEmployeeId.toString(),
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
    )


@Serializable
data class UpdateFutureShiftSeriesRequest(
    val selectedShiftId: String,
    val selectedShiftVersion: Long,

    val branchId: String,
    val clientId: String,
    val locationId: String,
    val siteId: String? = null,
    val employeeId: String? = null,

    val endDate: String,

    val startTime: String,
    val endTime: String,

    val daysOfWeek:
    List<String>,

    val billableOt: Boolean = false,
    val billableOnly: Boolean = false,

    val notes: String? = null,

    val breaks:
    List<CreateShiftSeriesBreakRequest> =
        emptyList(),

    val allowWarnings: Boolean = false,
)

@Serializable
data class UpdateFutureShiftSeriesResponse(
    val previousSeries:
    ShiftSeriesResponse,

    val newSeries:
    ShiftSeriesResponse,

    val cancelledShiftIds:
    List<String>,

    val shifts:
    List<ShiftResponse>,

    val warnings:
    List<ShiftSeriesOccurrenceWarningResponse>,
)
