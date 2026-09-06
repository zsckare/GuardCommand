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

    val clientId: String,
    val clientName: String,
    val locationId: String,
    val locationName: String,
    val locationTimezone: String?,
    val siteId: String?,
    val siteName: String?,
    val startLocalDateTime: String,
    val endLocalDateTime: String,

    val status: String,
    val requestedAt: String,
    val decisionNote: String? = null,
    val decidedAt: String? = null,
    val decidedByEmployeeName: String? = null,

    val currentEligibility: ShiftEligibilityResponse? = null,
)

@Serializable
data class OpenShiftDecisionRequest(
    val note: String? = null,
)

@Serializable
data class CreateShiftSwapRequest(
    val shiftId: String,
    val proposedEmployeeId: String? = null,
    val note: String? = null,
)

/**
 * One employee who can currently replace the requester on a concrete Shift.
 *
 * Candidates are evaluated through EmployeeShiftEligibilityService so this
 * response uses the same rules as Schedule, Coverage and final Swap approval.
 */
@Serializable
data class ShiftSwapCandidateResponse(
    val employeeId: String,
    val employeeName: String,
    val eligibility: ShiftEligibilityResponse,
)

/**
 * Complete Shift Swap representation used by both employee self-service and
 * the administrative review queue.
 *
 * replacementEligibility is populated for ACCEPTED swaps in the admin list.
 * It is intentionally recalculated instead of persisted so supervisors see
 * the current eligibility state immediately before making a decision.
 */
@Serializable
data class ShiftSwapResponse(
    val id: String,
    val shiftId: String,

    val requestedByEmployeeId: String,
    val requestedByEmployeeName: String,

    val proposedEmployeeId: String?,
    val proposedEmployeeName: String?,

    val acceptedByEmployeeId: String?,
    val acceptedByEmployeeName: String?,

    val clientId: String,
    val clientName: String,
    val locationId: String,
    val locationName: String,
    val locationTimezone: String?,
    val siteId: String?,
    val siteName: String?,
    val startLocalDateTime: String,
    val endLocalDateTime: String,

    val status: String,
    val employeeNote: String?,
    val supervisorNote: String?,
    val createdAt: String,
    val decidedAt: String?,
    val decidedByEmployeeName: String?,

    val replacementEligibility: ShiftEligibilityResponse? = null,

    val canAccept: Boolean = false,
    val canCancel: Boolean = false,
)

@Serializable
data class ShiftSwapDecisionRequest(
    val note: String? = null,
)
