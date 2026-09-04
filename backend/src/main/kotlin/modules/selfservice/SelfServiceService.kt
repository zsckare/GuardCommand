package com.modules.selfservice

import com.common.NotFoundException
import com.common.ValidationException
import com.database.dbQuery
import com.modules.operations.coverage.CoverageService
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftRepository
import java.util.UUID

class SelfServiceService(
    private val repository: SelfServiceRepository,
    private val shiftRepository: ShiftRepository,
    private val eligibilityService: EmployeeShiftEligibilityService,
    private val coverageService: CoverageService,
    private val shiftHoursCalculationService: ShiftHoursCalculationService,
) {
    suspend fun openShifts(companyId: UUID, employeeId: UUID): List<OpenShiftResponse> =
        repository.listOpenShiftRows(companyId, employeeId).map { row ->
            OpenShiftResponse(
                id = row.id.toString(),
                branchId = row.branchId.toString(),
                clientId = row.clientId.toString(),
                clientName = row.clientName,
                locationId = row.locationId.toString(),
                locationName = row.locationName,
                siteId = row.siteId?.toString(),
                siteName = row.siteName,
                startLocalDateTime = row.start.toString(),
                endLocalDateTime = row.end.toString(),
                durationHours = row.durationHours.toPlainString(),
                eligibility = eligibilityService.evaluate(companyId, employeeId, row.locationId, row.siteId, row.start, row.end, row.id),
                requestStatus = row.requestStatus,
            )
        }

    suspend fun requestOpenShift(companyId: UUID, employeeId: UUID, shiftId: UUID): OpenShiftRequestResponse {
        val shift = shiftRepository.findById(companyId, shiftId) ?: throw NotFoundException(message = "Shift not found.")
        if (shift.employeeId != null || shift.publicationStatus != ShiftPublicationStatus.PUBLISHED || shift.lifecycleStatus != ShiftLifecycleStatus.ACTIVE) {
            throw ValidationException(message = "Shift is no longer available in the Open Shift Marketplace.")
        }
        val eligibility = eligibilityService.evaluate(companyId, employeeId, shift.locationId, shift.siteId, shift.startLocalDateTime, shift.endLocalDateTime, shift.id)
        if (!eligibility.eligible) throw ValidationException(message = eligibility.reasons.filter { it.blocking }.joinToString(" ") { it.message })
        return try { repository.createOpenShiftRequest(companyId, shiftId, employeeId) }
        catch (_: Exception) { throw ValidationException(message = "An active request already exists for this Shift.") }
    }

    suspend fun cancelOpenShiftRequest(companyId: UUID, employeeId: UUID, requestId: UUID) =
        repository.cancelOwnOpenShiftRequest(companyId, requestId, employeeId)
            ?: throw ValidationException(message = "Only a pending Open Shift request can be cancelled.")

    suspend fun listOpenShiftRequests(companyId: UUID) = repository.listOpenShiftRequests(companyId)

    suspend fun approveOpenShiftRequest(companyId: UUID, requestId: UUID, actorEmployeeId: UUID, note: String?): OpenShiftRequestResponse {
        val request = repository.findRequest(companyId, requestId) ?: throw NotFoundException(message = "Open Shift request not found.")
        if (request.status != "REQUESTED") throw ValidationException(message = "Open Shift request is no longer pending.")
        val shift = shiftRepository.findById(companyId, UUID.fromString(request.shiftId)) ?: throw NotFoundException(message = "Shift not found.")
        val employeeId = UUID.fromString(request.employeeId)
        val eligibility = eligibilityService.evaluate(companyId, employeeId, shift.locationId, shift.siteId, shift.startLocalDateTime, shift.endLocalDateTime, shift.id)
        if (!eligibility.eligible) throw ValidationException(message = "Employee is no longer eligible: ${eligibility.reasons.filter { it.blocking }.joinToString(" ") { it.message }}")

        // Coverage performs the final optimistic-locking and overlap re-check.
        coverageService.assignUnassignedShift(companyId, shift.id, employeeId, actorEmployeeId)
        return repository.decideOpenShiftRequest(companyId, requestId, actorEmployeeId, "APPROVED", note?.trim())
            ?: throw ValidationException(message = "Open Shift request changed before approval completed.")
    }

    suspend fun rejectOpenShiftRequest(companyId: UUID, requestId: UUID, actorEmployeeId: UUID, note: String?) =
        repository.decideOpenShiftRequest(companyId, requestId, actorEmployeeId, "REJECTED", note?.trim())
            ?: throw ValidationException(message = "Only a pending Open Shift request can be rejected.")

    suspend fun createSwap(companyId: UUID, employeeId: UUID, request: CreateShiftSwapRequest): ShiftSwapResponse {
        val shiftId = request.shiftId.uuid("shiftId")
        val shift = shiftRepository.findById(companyId, shiftId) ?: throw NotFoundException(message = "Shift not found.")
        if (shift.employeeId != employeeId) throw ValidationException(message = "Employees may only request swaps for their own Shifts.")
        if (shift.lifecycleStatus != ShiftLifecycleStatus.ACTIVE || shift.publicationStatus != ShiftPublicationStatus.PUBLISHED) throw ValidationException(message = "Only active published Shifts can be swapped.")
        val proposed = request.proposedEmployeeId?.takeIf { it.isNotBlank() }?.uuid("proposedEmployeeId")
        return repository.createSwap(companyId, shiftId, employeeId, proposed, request.note?.trim()?.takeIf { it.isNotBlank() })
    }

    suspend fun ownSwaps(companyId: UUID, employeeId: UUID): List<ShiftSwapResponse> {
        return repository.listOwnSwaps(companyId, employeeId).mapNotNull { swap ->
            val requesterId = UUID.fromString(swap.requestedByEmployeeId)
            val isRequester = requesterId == employeeId
            val isTarget = swap.proposedEmployeeId == employeeId.toString()
            val isAcceptedByEmployee = swap.acceptedByEmployeeId == employeeId.toString()
            val isOpenCandidate =
                swap.status == "REQUESTED" &&
                        swap.proposedEmployeeId == null &&
                        !isRequester

            if (isOpenCandidate) {
                val shift = shiftRepository.findById(companyId, UUID.fromString(swap.shiftId))
                    ?: return@mapNotNull null
                val eligibility = eligibilityService.evaluate(
                    companyId = companyId,
                    employeeId = employeeId,
                    locationId = shift.locationId,
                    siteId = shift.siteId,
                    startLocalDateTime = shift.startLocalDateTime,
                    endLocalDateTime = shift.endLocalDateTime,
                    excludeShiftId = shift.id,
                )
                if (!eligibility.eligible) return@mapNotNull null
            }

            swap.copy(
                canAccept = swap.status == "REQUESTED" && !isRequester && (isTarget || isOpenCandidate),
                canCancel = isRequester && swap.status in setOf("REQUESTED", "ACCEPTED"),
            )
        }
    }

    suspend fun allSwaps(companyId: UUID) = repository.listAllSwaps(companyId)

    suspend fun acceptSwap(companyId: UUID, swapId: UUID, employeeId: UUID): ShiftSwapResponse {
        val swap = repository.findSwap(companyId, swapId) ?: throw NotFoundException(message = "Shift Swap not found.")
        val shift = shiftRepository.findById(companyId, UUID.fromString(swap.shiftId)) ?: throw NotFoundException(message = "Shift not found.")
        val eligibility = eligibilityService.evaluate(companyId, employeeId, shift.locationId, shift.siteId, shift.startLocalDateTime, shift.endLocalDateTime, shift.id)
        if (!eligibility.eligible) throw ValidationException(message = eligibility.reasons.filter { it.blocking }.joinToString(" ") { it.message })
        return repository.acceptSwap(companyId, swapId, employeeId) ?: throw ValidationException(message = "Shift Swap cannot be accepted.")
    }

    suspend fun cancelSwap(companyId: UUID, swapId: UUID, employeeId: UUID) =
        repository.cancelSwap(companyId, swapId, employeeId) ?: throw ValidationException(message = "Shift Swap cannot be cancelled.")

    suspend fun approveSwap(companyId: UUID, swapId: UUID, actorEmployeeId: UUID, note: String?): ShiftSwapResponse {
        val swap = repository.findSwap(companyId, swapId) ?: throw NotFoundException(message = "Shift Swap not found.")
        if (swap.status != "ACCEPTED") throw ValidationException(message = "Shift Swap must be accepted by another employee before approval.")
        val replacementId = swap.acceptedByEmployeeId?.let(UUID::fromString) ?: throw ValidationException(message = "Shift Swap has no accepted replacement.")
        val shiftId = UUID.fromString(swap.shiftId)
        val shift = shiftRepository.findById(companyId, shiftId) ?: throw NotFoundException(message = "Shift not found.")
        val eligibility = eligibilityService.evaluate(companyId, replacementId, shift.locationId, shift.siteId, shift.startLocalDateTime, shift.endLocalDateTime, shift.id)
        if (!eligibility.eligible) throw ValidationException(message = "Replacement is no longer eligible: ${eligibility.reasons.filter { it.blocking }.joinToString(" ") { it.message }}")

        val previousEmployeeId = shift.employeeId
        dbQuery {
            val current = shiftRepository.findByIdInTransaction(companyId, shiftId) ?: throw ValidationException(message = "Shift not found.")
            if (current.employeeId != UUID.fromString(swap.requestedByEmployeeId)) throw ValidationException(message = "Shift assignment changed before Swap approval.")
            shiftRepository.assignEmployeeInTransaction(companyId, shiftId, current.version, replacementId, actorEmployeeId)
                ?: throw ValidationException(message = "Shift changed before Swap approval.")
        }
        shiftHoursCalculationService.recalculatePayrollAndBilling(companyId, shiftId, previousEmployeeId, replacementId)
        return repository.decideSwap(companyId, swapId, actorEmployeeId, "APPROVED", note?.trim())
            ?: throw ValidationException(message = "Shift Swap changed before approval completed.")
    }

    suspend fun rejectSwap(companyId: UUID, swapId: UUID, actorEmployeeId: UUID, note: String?) =
        repository.decideSwap(companyId, swapId, actorEmployeeId, "REJECTED", note?.trim())
            ?: throw ValidationException(message = "Only an accepted Shift Swap can be rejected.")
}

private fun String.uuid(field: String): UUID = try { UUID.fromString(trim()) } catch (_: Exception) { throw ValidationException(message = "$field must be a valid UUID.") }
