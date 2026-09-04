package com.modules.selfservice

import com.common.NotFoundException
import com.common.ValidationException
import com.database.dbQuery
import com.modules.operations.coverage.CoverageService
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftRepository
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import java.sql.SQLException
import java.util.UUID

class SelfServiceService(
    private val repository: SelfServiceRepository,
    private val shiftRepository: ShiftRepository,
    private val eligibilityService: EmployeeShiftEligibilityService,
    private val coverageService: CoverageService,
    private val shiftHoursCalculationService: ShiftHoursCalculationService,
) {
    suspend fun openShifts(
        companyId: UUID,
        employeeId: UUID,
    ): List<OpenShiftResponse> =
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
                eligibility = eligibilityService.evaluate(
                    companyId,
                    employeeId,
                    row.locationId,
                    row.siteId,
                    row.start,
                    row.end,
                    row.id,
                ),
                requestStatus = row.requestStatus,
            )
        }

    suspend fun requestOpenShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): OpenShiftRequestResponse {
        val shift =
            shiftRepository.findById(companyId, shiftId)
                ?: throw NotFoundException(message = "Shift not found.")

        if (
            shift.employeeId != null ||
            shift.publicationStatus != ShiftPublicationStatus.PUBLISHED ||
            shift.lifecycleStatus != ShiftLifecycleStatus.ACTIVE
        ) {
            throw ValidationException(
                message = "Shift is no longer available in the Open Shift Marketplace.",
            )
        }

        val eligibility =
            eligibilityService.evaluate(
                companyId,
                employeeId,
                shift.locationId,
                shift.siteId,
                shift.startLocalDateTime,
                shift.endLocalDateTime,
                shift.id,
            )

        if (!eligibility.eligible) {
            throw ValidationException(
                message =
                    eligibility.reasons
                        .filter { it.blocking }
                        .joinToString(" ") { it.message },
            )
        }

        return try {
            repository.createOpenShiftRequest(
                companyId,
                shiftId,
                employeeId,
            )
        } catch (_: Exception) {
            throw ValidationException(
                message = "An active request already exists for this Shift.",
            )
        }
    }

    suspend fun cancelOpenShiftRequest(
        companyId: UUID,
        employeeId: UUID,
        requestId: UUID,
    ) =
        repository.cancelOwnOpenShiftRequest(
            companyId,
            requestId,
            employeeId,
        ) ?: throw ValidationException(
            message = "Only a pending Open Shift request can be cancelled.",
        )

    suspend fun listOpenShiftRequests(
        companyId: UUID,
    ) =
        repository.listOpenShiftRequests(companyId)

    suspend fun approveOpenShiftRequest(
        companyId: UUID,
        requestId: UUID,
        actorEmployeeId: UUID,
        note: String?,
    ): OpenShiftRequestResponse {
        val request =
            repository.findRequest(companyId, requestId)
                ?: throw NotFoundException(message = "Open Shift request not found.")

        if (request.status != "REQUESTED") {
            throw ValidationException(
                message = "Open Shift request is no longer pending.",
            )
        }

        val shift =
            shiftRepository.findById(
                companyId,
                UUID.fromString(request.shiftId),
            ) ?: throw NotFoundException(message = "Shift not found.")

        val employeeId =
            UUID.fromString(request.employeeId)

        val eligibility =
            eligibilityService.evaluate(
                companyId,
                employeeId,
                shift.locationId,
                shift.siteId,
                shift.startLocalDateTime,
                shift.endLocalDateTime,
                shift.id,
            )

        if (!eligibility.eligible) {
            throw ValidationException(
                message =
                    "Employee is no longer eligible: ${
                        eligibility.reasons
                            .filter { it.blocking }
                            .joinToString(" ") { it.message }
                    }",
            )
        }

        coverageService.assignUnassignedShift(
            companyId,
            shift.id,
            employeeId,
            actorEmployeeId,
        )

        return repository.decideOpenShiftRequest(
            companyId,
            requestId,
            actorEmployeeId,
            "APPROVED",
            note.normalizedNote(),
        ) ?: throw ValidationException(
            message = "Open Shift request changed before approval completed.",
        )
    }

    suspend fun rejectOpenShiftRequest(
        companyId: UUID,
        requestId: UUID,
        actorEmployeeId: UUID,
        note: String?,
    ) =
        repository.decideOpenShiftRequest(
            companyId,
            requestId,
            actorEmployeeId,
            "REJECTED",
            note.normalizedNote(),
        ) ?: throw ValidationException(
            message = "Only a pending Open Shift request can be rejected.",
        )

    /**
     * Creates an employee-owned Shift Swap.
     *
     * A concrete proposed employee is optional. When present, that employee is
     * validated immediately so a requester cannot target an ineligible guard.
     * Final acceptance and supervisor approval still revalidate eligibility.
     */
    suspend fun createSwap(
        companyId: UUID,
        employeeId: UUID,
        request: CreateShiftSwapRequest,
    ): ShiftSwapResponse {
        val shiftId = request.shiftId.uuid("shiftId")

        repository.expireStaleSwaps(companyId)

        val shift =
            shiftRepository.findById(companyId, shiftId)
                ?: throw NotFoundException(message = "Shift not found.")

        validateShiftCanBeSwapped(
            shiftEmployeeId = shift.employeeId,
            requesterEmployeeId = employeeId,
            publicationStatus = shift.publicationStatus,
            lifecycleStatus = shift.lifecycleStatus,
        )

        if (!repository.isShiftStartInFuture(companyId, shiftId)) {
            throw ValidationException(
                message = "A Shift Swap can only be requested before the Shift starts.",
            )
        }

        if (repository.hasActiveSwapForShift(companyId, shiftId)) {
            throw ValidationException(
                message = "This Shift already has an active Swap request.",
            )
        }

        val proposedEmployeeId =
            request.proposedEmployeeId
                ?.takeIf { it.isNotBlank() }
                ?.uuid("proposedEmployeeId")

        if (proposedEmployeeId == employeeId) {
            throw ValidationException(
                message = "You cannot propose yourself as the replacement.",
            )
        }

        if (proposedEmployeeId != null) {
            val eligibility =
                eligibilityService.evaluate(
                    companyId = companyId,
                    employeeId = proposedEmployeeId,
                    locationId = shift.locationId,
                    siteId = shift.siteId,
                    startLocalDateTime = shift.startLocalDateTime,
                    endLocalDateTime = shift.endLocalDateTime,
                    excludeShiftId = shift.id,
                )

            if (!eligibility.eligible) {
                throw ValidationException(
                    message =
                        "Proposed replacement is not eligible: ${
                            eligibility.reasons
                                .filter { it.blocking }
                                .joinToString(" ") { it.message }
                        }",
                )
            }
        }

        return try {
            repository.createSwap(
                companyId = companyId,
                shiftId = shiftId,
                requester = employeeId,
                proposed = proposedEmployeeId,
                note = request.note.normalizedNote(),
            )
        } catch (error: SQLException) {
            if (error.sqlState == "23505") {
                throw ValidationException(
                    message = "This Shift already has an active Swap request.",
                )
            }

            throw error
        }
    }

    /**
     * Returns currently eligible replacements for one of the requester's own
     * Shifts. Non-blocking warnings such as projected overtime are preserved.
     */
    suspend fun swapCandidates(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): List<ShiftSwapCandidateResponse> {
        repository.expireStaleSwaps(companyId)

        val shift =
            shiftRepository.findById(companyId, shiftId)
                ?: throw NotFoundException(message = "Shift not found.")

        validateShiftCanBeSwapped(
            shiftEmployeeId = shift.employeeId,
            requesterEmployeeId = employeeId,
            publicationStatus = shift.publicationStatus,
            lifecycleStatus = shift.lifecycleStatus,
        )

        if (!repository.isShiftStartInFuture(companyId, shiftId)) {
            throw ValidationException(
                message = "Replacement candidates are only available before the Shift starts.",
            )
        }

        return repository
            .listSwapCandidateRows(companyId, employeeId)
            .mapNotNull { candidate ->
                val eligibility =
                    eligibilityService.evaluate(
                        companyId = companyId,
                        employeeId = candidate.employeeId,
                        locationId = shift.locationId,
                        siteId = shift.siteId,
                        startLocalDateTime = shift.startLocalDateTime,
                        endLocalDateTime = shift.endLocalDateTime,
                        excludeShiftId = shift.id,
                    )

                if (!eligibility.eligible) {
                    null
                } else {
                    ShiftSwapCandidateResponse(
                        employeeId = candidate.employeeId.toString(),
                        employeeName = candidate.employeeName,
                        eligibility = eligibility,
                    )
                }
            }
    }

    /**
     * Employee view: requester history + targeted swaps + eligible open swaps.
     */
    suspend fun ownSwaps(
        companyId: UUID,
        employeeId: UUID,
    ): List<ShiftSwapResponse> {
        repository.expireStaleSwaps(companyId)

        return repository
            .listOwnSwaps(companyId, employeeId)
            .mapNotNull { swap ->
                val requesterId =
                    UUID.fromString(swap.requestedByEmployeeId)

                val isRequester =
                    requesterId == employeeId

                val isTarget =
                    swap.proposedEmployeeId ==
                            employeeId.toString()

                val isOpenCandidate =
                    swap.status == "REQUESTED" &&
                            swap.proposedEmployeeId == null &&
                            !isRequester

                if (isOpenCandidate) {
                    val shift =
                        shiftRepository.findById(
                            companyId,
                            UUID.fromString(swap.shiftId),
                        ) ?: return@mapNotNull null

                    if (
                        shift.employeeId != requesterId ||
                        shift.lifecycleStatus != ShiftLifecycleStatus.ACTIVE ||
                        shift.publicationStatus != ShiftPublicationStatus.PUBLISHED
                    ) {
                        return@mapNotNull null
                    }

                    val eligibility =
                        eligibilityService.evaluate(
                            companyId = companyId,
                            employeeId = employeeId,
                            locationId = shift.locationId,
                            siteId = shift.siteId,
                            startLocalDateTime = shift.startLocalDateTime,
                            endLocalDateTime = shift.endLocalDateTime,
                            excludeShiftId = shift.id,
                        )

                    if (!eligibility.eligible) {
                        return@mapNotNull null
                    }
                }

                swap.copy(
                    canAccept =
                        swap.status == "REQUESTED" &&
                                !isRequester &&
                                (isTarget || isOpenCandidate),
                    canCancel =
                        isRequester &&
                                swap.status in
                                setOf("REQUESTED", "ACCEPTED"),
                )
            }
    }

    /**
     * Administrative queue. Current eligibility is attached to ACCEPTED swaps
     * so the supervisor sees blocking reasons and projected overtime before
     * clicking Approve.
     */
    suspend fun allSwaps(
        companyId: UUID,
    ): List<ShiftSwapResponse> {
        repository.expireStaleSwaps(companyId)

        return repository
            .listAllSwaps(companyId)
            .map { swap ->
                if (
                    swap.status != "ACCEPTED" ||
                    swap.acceptedByEmployeeId == null
                ) {
                    swap
                } else {
                    val shift =
                        shiftRepository.findById(
                            companyId,
                            UUID.fromString(swap.shiftId),
                        )

                    val eligibility =
                        if (shift == null) {
                            ShiftEligibilityResponse(
                                eligible = false,
                                reasons =
                                    listOf(
                                        EligibilityReasonResponse(
                                            code = "SHIFT_NOT_FOUND",
                                            message = "The Shift no longer exists.",
                                        ),
                                    ),
                            )
                        } else if (
                            shift.employeeId !=
                            UUID.fromString(
                                swap.requestedByEmployeeId,
                            )
                        ) {
                            ShiftEligibilityResponse(
                                eligible = false,
                                reasons =
                                    listOf(
                                        EligibilityReasonResponse(
                                            code = "SHIFT_ASSIGNMENT_CHANGED",
                                            message = "The Shift assignment changed after this Swap was created.",
                                        ),
                                    ),
                            )
                        } else {
                            eligibilityService.evaluate(
                                companyId = companyId,
                                employeeId =
                                    UUID.fromString(
                                        swap.acceptedByEmployeeId,
                                    ),
                                locationId = shift.locationId,
                                siteId = shift.siteId,
                                startLocalDateTime =
                                    shift.startLocalDateTime,
                                endLocalDateTime =
                                    shift.endLocalDateTime,
                                excludeShiftId = shift.id,
                            )
                        }

                    swap.copy(
                        replacementEligibility = eligibility,
                    )
                }
            }
    }

    suspend fun acceptSwap(
        companyId: UUID,
        swapId: UUID,
        employeeId: UUID,
    ): ShiftSwapResponse {
        repository.expireStaleSwaps(companyId)

        val swap =
            repository.findSwap(companyId, swapId)
                ?: throw NotFoundException(message = "Shift Swap not found.")

        if (swap.status != "REQUESTED") {
            throw ValidationException(
                message = "Shift Swap is no longer available for acceptance.",
            )
        }

        val requesterId =
            UUID.fromString(swap.requestedByEmployeeId)

        if (requesterId == employeeId) {
            throw ValidationException(
                message = "You cannot accept your own Shift Swap.",
            )
        }

        if (
            swap.proposedEmployeeId != null &&
            swap.proposedEmployeeId != employeeId.toString()
        ) {
            throw ValidationException(
                message = "This Shift Swap was proposed to another employee.",
            )
        }

        val shift =
            shiftRepository.findById(
                companyId,
                UUID.fromString(swap.shiftId),
            ) ?: throw NotFoundException(message = "Shift not found.")

        if (
            shift.employeeId != requesterId ||
            shift.lifecycleStatus != ShiftLifecycleStatus.ACTIVE ||
            shift.publicationStatus != ShiftPublicationStatus.PUBLISHED ||
            !repository.isShiftStartInFuture(companyId, shift.id)
        ) {
            throw ValidationException(
                message = "The Shift changed or already started, so this Swap can no longer be accepted.",
            )
        }

        val eligibility =
            eligibilityService.evaluate(
                companyId = companyId,
                employeeId = employeeId,
                locationId = shift.locationId,
                siteId = shift.siteId,
                startLocalDateTime = shift.startLocalDateTime,
                endLocalDateTime = shift.endLocalDateTime,
                excludeShiftId = shift.id,
            )

        if (!eligibility.eligible) {
            throw ValidationException(
                message =
                    eligibility.reasons
                        .filter { it.blocking }
                        .joinToString(" ") { it.message },
            )
        }

        return repository.acceptSwap(
            companyId,
            swapId,
            employeeId,
        ) ?: throw ValidationException(
            message = "Shift Swap cannot be accepted.",
        )
    }

    suspend fun cancelSwap(
        companyId: UUID,
        swapId: UUID,
        employeeId: UUID,
    ) =
        repository.cancelSwap(
            companyId,
            swapId,
            employeeId,
        ) ?: throw ValidationException(
            message = "Shift Swap cannot be cancelled.",
        )

    suspend fun approveSwap(
        companyId: UUID,
        swapId: UUID,
        actorEmployeeId: UUID,
        note: String?,
    ): ShiftSwapResponse {
        repository.expireStaleSwaps(companyId)

        val swap =
            repository.findSwap(companyId, swapId)
                ?: throw NotFoundException(message = "Shift Swap not found.")

        if (swap.status != "ACCEPTED") {
            throw ValidationException(
                message = "Shift Swap must be accepted by another employee before approval.",
            )
        }

        val replacementId =
            swap.acceptedByEmployeeId
                ?.let(UUID::fromString)
                ?: throw ValidationException(
                    message = "Shift Swap has no accepted replacement.",
                )

        val requesterId =
            UUID.fromString(swap.requestedByEmployeeId)

        val shiftId =
            UUID.fromString(swap.shiftId)

        val shift =
            shiftRepository.findById(companyId, shiftId)
                ?: throw NotFoundException(message = "Shift not found.")

        if (
            shift.employeeId != requesterId ||
            shift.lifecycleStatus != ShiftLifecycleStatus.ACTIVE ||
            shift.publicationStatus != ShiftPublicationStatus.PUBLISHED ||
            !repository.isShiftStartInFuture(companyId, shift.id)
        ) {
            throw ValidationException(
                message = "The Shift changed or already started, so this Swap can no longer be approved.",
            )
        }

        val eligibility =
            eligibilityService.evaluate(
                companyId = companyId,
                employeeId = replacementId,
                locationId = shift.locationId,
                siteId = shift.siteId,
                startLocalDateTime = shift.startLocalDateTime,
                endLocalDateTime = shift.endLocalDateTime,
                excludeShiftId = shift.id,
            )

        if (!eligibility.eligible) {
            throw ValidationException(
                message =
                    "Replacement is no longer eligible: ${
                        eligibility.reasons
                            .filter { it.blocking }
                            .joinToString(" ") { it.message }
                    }",
            )
        }

        val previousEmployeeId =
            shift.employeeId

        dbQuery {
            val current =
                shiftRepository.findByIdInTransaction(
                    companyId,
                    shiftId,
                ) ?: throw ValidationException(
                    message = "Shift not found.",
                )

            if (current.employeeId != requesterId) {
                throw ValidationException(
                    message = "Shift assignment changed before Swap approval.",
                )
            }

            shiftRepository.assignEmployeeInTransaction(
                companyId,
                shiftId,
                current.version,
                replacementId,
                actorEmployeeId,
            ) ?: throw ValidationException(
                message = "Shift changed before Swap approval.",
            )
        }

        shiftHoursCalculationService
            .recalculatePayrollAndBilling(
                companyId,
                shiftId,
                previousEmployeeId,
                replacementId,
            )

        return repository.decideSwap(
            companyId,
            swapId,
            actorEmployeeId,
            "APPROVED",
            note.normalizedNote(),
        ) ?: throw ValidationException(
            message = "Shift Swap changed before approval completed.",
        )
    }

    suspend fun rejectSwap(
        companyId: UUID,
        swapId: UUID,
        actorEmployeeId: UUID,
        note: String?,
    ) =
        repository.decideSwap(
            companyId,
            swapId,
            actorEmployeeId,
            "REJECTED",
            note.normalizedNote(),
        ) ?: throw ValidationException(
            message = "Only an accepted Shift Swap can be rejected.",
        )

    private fun validateShiftCanBeSwapped(
        shiftEmployeeId: UUID?,
        requesterEmployeeId: UUID,
        publicationStatus: ShiftPublicationStatus,
        lifecycleStatus: ShiftLifecycleStatus,
    ) {
        if (shiftEmployeeId != requesterEmployeeId) {
            throw ValidationException(
                message = "Employees may only request swaps for their own Shifts.",
            )
        }

        if (
            lifecycleStatus != ShiftLifecycleStatus.ACTIVE ||
            publicationStatus != ShiftPublicationStatus.PUBLISHED
        ) {
            throw ValidationException(
                message = "Only active published Shifts can be swapped.",
            )
        }
    }
}

private fun String.uuid(
    field: String,
): UUID =
    try {
        UUID.fromString(trim())
    } catch (_: Exception) {
        throw ValidationException(
            message = "$field must be a valid UUID.",
        )
    }

private fun String?.normalizedNote(): String? =
    this
        ?.trim()

        ?.takeIf { it.isNotBlank() }
        ?.take(500)
