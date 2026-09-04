package com.modules.selfservice

import kotlinx.serialization.Serializable

@Serializable
data class EligibilityReasonResponse(
    val code: String,
    val message: String,
    val blocking: Boolean = true,
)

@Serializable
data class ShiftEligibilityResponse(
    val eligible: Boolean,
    val reasons: List<EligibilityReasonResponse>,
    val projectedWeeklyHours: String? = null,
)

@Serializable
data class OpenShiftResponse(
    val id: String,
    val branchId: String,
    val clientId: String,
    val clientName: String,
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,
    val startLocalDateTime: String,
    val endLocalDateTime: String,
    val durationHours: String,
    val eligibility: ShiftEligibilityResponse,
    val requestStatus: String? = null,
)

@Serializable
data class OpenShiftRequestResponse(
    val id: String,
    val shiftId: String,
    val employeeId: String,
    val employeeName: String,
    val status: String,
    val requestedAt: String,
    val decisionNote: String? = null,
)

@Serializable
data class OpenShiftDecisionRequest(val note: String? = null)

@Serializable
data class CreateShiftSwapRequest(
    val shiftId: String,
    val proposedEmployeeId: String? = null,
    val note: String? = null,
)

@Serializable
data class ShiftSwapResponse(
    val id: String,
    val shiftId: String,
    val requestedByEmployeeId: String,
    val requestedByEmployeeName: String,
    val proposedEmployeeId: String?,
    val acceptedByEmployeeId: String?,
    val status: String,
    val employeeNote: String?,
    val supervisorNote: String?,
    val createdAt: String,
    val canAccept: Boolean = false,
    val canCancel: Boolean = false,
)

@Serializable
data class ShiftSwapDecisionRequest(val note: String? = null)
