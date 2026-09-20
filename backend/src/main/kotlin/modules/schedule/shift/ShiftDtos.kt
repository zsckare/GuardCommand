package com.modules.schedule.shift

import kotlinx.serialization.Serializable

@Serializable
data class ShiftResponse(
    val id: String,

    val companyId: String,
    val branchId: String,
    val clientId: String,
    val locationId: String,
    val siteId: String?,
    val employeeId: String?,

    val shiftSeriesId: String?,

    val startLocalDateTime: String,
    val endLocalDateTime: String,

    val employeeClockInUtc: String?,
    val employeeClockOutUtc: String?,

    val payrollClockInUtc: String?,
    val payrollClockOutUtc: String?,

    val billingClockInUtc: String?,
    val billingClockOutUtc: String?,

    val billableOt: Boolean,
    val billableOnly: Boolean,

    val publicationStatus: String,
    val lifecycleStatus: String,

    val notes: String?,

    val version: Long,

    val breaks: List<ShiftBreakResponse>,

    val createdByEmployeeId: String,
    val updatedByEmployeeId: String,

    val publishedByEmployeeId: String?,
    val publishedAt: String?,

    val employeeConfirmedAt: String?,
    val employeeConfirmedVersion: Long?,

    val cancelledAt: String?,

    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class ShiftBreakResponse(
    val id: String,
    val breakTypeId: String,

    val startLocalDateTime: String?,
    val endLocalDateTime: String?,

    val durationMinutes: Int,

    /*
     * Actual break clocks recorded by the employee.
     *
     * The web panel uses these values to derive:
     * Scheduled -> On break -> Completed.
     */
    val employeeClockInUtc: String?,
    val employeeClockOutUtc: String?,
)

@Serializable
data class CreateShiftRequest(
    val branchId: String,
    val clientId: String,
    val locationId: String,

    val siteId: String? = null,

    /*
     * null = Open Shift
     */
    val employeeId: String? = null,

    val startLocalDateTime: String,
    val endLocalDateTime: String,

    val billableOt: Boolean = false,
    val billableOnly: Boolean = false,

    val notes: String? = null,

    // Required when editing a shift that is already published.
    val changeReason: String? = null,

    val breaks:
    List<CreateShiftBreakRequest> =
        emptyList(),
)

@Serializable
data class CreateShiftBreakRequest(
    val breakTypeId: String,

    val startLocalDateTime: String? = null,
    val endLocalDateTime: String? = null,

    val durationMinutes: Int,
)

@Serializable
data class UpdateShiftRequest(
    /*
     * Required for optimistic concurrency.
     */
    val version: Long,

    val branchId: String,
    val clientId: String,
    val locationId: String,

    val siteId: String? = null,
    val employeeId: String? = null,

    val startLocalDateTime: String,
    val endLocalDateTime: String,

    val billableOt: Boolean = false,
    val billableOnly: Boolean = false,

    val notes: String? = null,

    val breaks:
    List<CreateShiftBreakRequest> =
        emptyList(),

    val changeReason: String? = null,
)

@Serializable
data class CancelShiftRequest(
    val version: Long,
)

@Serializable
data class ShiftConflictCheckResponse(
    val conflict: Boolean,
    val conflictingShiftId: String? = null,
    val conflictingStartLocalDateTime: String? = null,
    val conflictingEndLocalDateTime: String? = null,
)

data class ShiftDetails(
    val shift: Shift,
    val breaks: List<ShiftBreak>,
)

fun ShiftDetails.toResponse():
        ShiftResponse =
    ShiftResponse(
        id =
            shift.id.toString(),

        companyId =
            shift.companyId.toString(),

        branchId =
            shift.branchId.toString(),

        clientId =
            shift.clientId.toString(),

        locationId =
            shift.locationId.toString(),

        siteId =
            shift.siteId?.toString(),

        employeeId =
            shift.employeeId?.toString(),

        shiftSeriesId =
            shift.shiftSeriesId?.toString(),

        startLocalDateTime =
            shift.startLocalDateTime
                .toString(),

        endLocalDateTime =
            shift.endLocalDateTime
                .toString(),

        employeeClockInUtc =
            shift.employeeClockInUtc
                ?.toString(),

        employeeClockOutUtc =
            shift.employeeClockOutUtc
                ?.toString(),

        payrollClockInUtc =
            shift.payrollClockInUtc
                ?.toString(),

        payrollClockOutUtc =
            shift.payrollClockOutUtc
                ?.toString(),

        billingClockInUtc =
            shift.billingClockInUtc
                ?.toString(),

        billingClockOutUtc =
            shift.billingClockOutUtc
                ?.toString(),

        billableOt =
            shift.billableOt,

        billableOnly =
            shift.billableOnly,

        publicationStatus =
            shift.publicationStatus.name,

        lifecycleStatus =
            shift.lifecycleStatus.name,

        notes =
            shift.notes,

        version =
            shift.version,

        breaks =
            breaks.map {
                it.toResponse()
            },

        createdByEmployeeId =
            shift.createdByEmployeeId
                .toString(),

        updatedByEmployeeId =
            shift.updatedByEmployeeId
                .toString(),

        publishedByEmployeeId =
            shift.publishedByEmployeeId
                ?.toString(),

        publishedAt =
            shift.publishedAt
                ?.toString(),

        employeeConfirmedAt =
            shift.employeeConfirmedAt
                ?.toString(),

        employeeConfirmedVersion =
            shift.employeeConfirmedVersion,

        cancelledAt =
            shift.cancelledAt
                ?.toString(),

        createdAt =
            shift.createdAt
                .toString(),

        updatedAt =
            shift.updatedAt
                .toString(),
    )

private fun ShiftBreak.toResponse():
        ShiftBreakResponse =
    ShiftBreakResponse(
        id =
            id.toString(),

        breakTypeId =
            breakTypeId.toString(),

        startLocalDateTime =
            startLocalDateTime
                ?.toString(),

        endLocalDateTime =
            endLocalDateTime
                ?.toString(),

        durationMinutes =
            durationMinutes,

        employeeClockInUtc =
            employeeClockInUtc
                ?.toString(),

        employeeClockOutUtc =
            employeeClockOutUtc
                ?.toString(),
    )