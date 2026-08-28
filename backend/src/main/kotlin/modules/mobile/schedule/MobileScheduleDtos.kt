package com.modules.mobile.schedule

import kotlinx.serialization.Serializable

/**
 * Mobile-facing schedule DTO.
 *
 * Unlike the administrative ShiftResponse, this response is intentionally
 * employee-focused: it contains display-ready Client/Location/Site data and
 * omits payroll/billing/internal audit fields that the guard does not need.
 */
@Serializable
data class MobileShiftResponse(
    val id: String,
    val version: Long,
    val startLocalDateTime: String,
    val endLocalDateTime: String,
    val employeeClockInUtc: String?,
    val employeeClockOutUtc: String?,

    val employeeConfirmedAt: String?,
    val employeeConfirmedVersion: Long?,

    val publicationStatus: String,
    val lifecycleStatus: String,
    val notes: String?,
    val client: MobileShiftClientResponse,
    val location: MobileShiftLocationResponse,
    val site: MobileShiftSiteResponse?,
    val breaks: List<MobileShiftBreakResponse>,
)

@Serializable
data class MobileShiftClientResponse(
    val id: String,
    val name: String,
)

@Serializable
data class MobileShiftLocationResponse(
    val id: String,
    val name: String,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,
    val timezone: String?,
)

@Serializable
data class MobileShiftSiteResponse(
    val id: String,
    val name: String,
)

@Serializable
data class MobileShiftBreakResponse(
    val id: String,
    val breakTypeName: String,
    val payrollTreatment: String,
    val startLocalDateTime: String?,
    val endLocalDateTime: String?,
    val durationMinutes: Int,
    val employeeClockInUtc: String?,
    val employeeClockOutUtc: String?,
)
