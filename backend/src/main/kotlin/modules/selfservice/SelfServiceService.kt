package com.modules.selfservice

import com.common.NotFoundException
import com.common.ValidationException
import com.database.dbQuery
import com.modules.operations.coverage.CoverageService
import com.modules.notifications.NotificationService
import com.modules.notifications.NotificationType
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
    private val notificationService: NotificationService,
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
        repository.expireStaleOpenShiftRequests(
            companyId,
        )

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

        val created =
            try {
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

        repository.findEmployeesWithPermission(
            companyId,
            "schedule.open_shift.approve",
        ).forEach { supervisorId ->
            if (supervisorId != employeeId) {
                notificationService.tryNotify(
                    companyId = companyId,
                    employeeId = supervisorId,
                    type = NotificationType.OPEN_SHIFT_REQUESTED,
                    title = "Open Shift request",
                    message =
                        "${created.employeeName} requested ${created.locationName} on ${created.startLocalDateTime}.",
                    entityType = "OPEN_SHIFT_REQUEST",
                    entityId = UUID.fromString(created.id),
                    actionPath = "/operations/open-shift-requests",
                    metadata = mapOf("shiftId" to created.shiftId),
                )
            }
        }

        return created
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
    ): List<OpenShiftRequestResponse> {
        repository.expireStaleOpenShiftRequests(
            companyId,
        )

        return repository
            .listOpenShiftRequests(
                companyId,
            )
            .map { request ->
                if (
                    request.status !=
                    "REQUESTED"
                ) {
                    request
                } else {
                    val shift =
                        shiftRepository.findById(
                            companyId,
                            UUID.fromString(
                                request.shiftId,
                            ),
                        )

                    val eligibility =
                        if (
                            shift == null ||
                            shift.employeeId != null ||
                            shift.lifecycleStatus !=
                            ShiftLifecycleStatus.ACTIVE ||
                            shift.publicationStatus !=
                            ShiftPublicationStatus.PUBLISHED
                        ) {
                            ShiftEligibilityResponse(
                                eligible = false,
                                reasons =
                                    listOf(
                                        EligibilityReasonResponse(
                                            code = "SHIFT_NOT_AVAILABLE",
                                            message = "The Shift is no longer available for assignment.",
                                        ),
                                    ),
                            )
                        } else {
                            eligibilityService.evaluate(
                                companyId = companyId,
                                employeeId =
                                    UUID.fromString(
                                        request.employeeId,
                                    ),
                                locationId =
                                    shift.locationId,
                                siteId =
                                    shift.siteId,
                                startLocalDateTime =
                                    shift.startLocalDateTime,
                                endLocalDateTime =
                                    shift.endLocalDateTime,
                                excludeShiftId =
                                    shift.id,
                            )
                        }

                    request.copy(
                        currentEligibility =
                            eligibility,
                    )
                }
            }
    }

    suspend fun approveOpenShiftRequest(
        companyId: UUID,
        requestId: UUID,
        actorEmployeeId: UUID,
        note: String?,
    ): OpenShiftRequestResponse {
        repository.expireStaleOpenShiftRequests(
            companyId,
        )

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

        val approved =
            repository.decideOpenShiftRequest(
                companyId,
                requestId,
                actorEmployeeId,
                "APPROVED",
                note.normalizedNote(),
            ) ?: throw ValidationException(
                message = "Open Shift request changed before approval completed.",
            )

        notificationService.tryNotify(
            companyId = companyId,
            employeeId = employeeId,
            type = NotificationType.OPEN_SHIFT_APPROVED,
            title = "Open Shift approved",
            message =
                "${request.locationName} on ${request.startLocalDateTime} was assigned to you.",
            entityType = "OPEN_SHIFT_REQUEST",
            entityId = requestId,
            actionPath = "/more/open-shifts",
            metadata = mapOf("shiftId" to request.shiftId),
        )

        return approved
    }

    suspend fun rejectOpenShiftRequest(
        companyId: UUID,
        requestId: UUID,
        actorEmployeeId: UUID,
        note: String?,
    ): OpenShiftRequestResponse {
        val request =
            repository.findRequest(companyId, requestId)
                ?: throw NotFoundException(message = "Open Shift request not found.")

        val rejected =
            repository.decideOpenShiftRequest(
                companyId,
                requestId,
                actorEmployeeId,
                "REJECTED",
                note.normalizedNote(),
            ) ?: throw ValidationException(
                message = "Only a pending Open Shift request can be rejected.",
            )

        notificationService.tryNotify(
            companyId = companyId,
            employeeId = UUID.fromString(request.employeeId),
            type = NotificationType.OPEN_SHIFT_REJECTED,
            title = "Open Shift request rejected",
            message =
                "${request.locationName} on ${request.startLocalDateTime} was not assigned to you.",
            entityType = "OPEN_SHIFT_REQUEST",
            entityId = requestId,
            actionPath = "/more/open-shifts",
            metadata = mapOf("shiftId" to request.shiftId),
        )

        return rejected
    }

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

        val created =
            try {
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

        if (proposedEmployeeId != null) {
            notificationService.tryNotify(
                companyId = companyId,
                employeeId = proposedEmployeeId,
                type = NotificationType.SHIFT_SWAP_PROPOSED,
                title = "Shift Swap proposed to you",
                message =
                    "${created.requestedByEmployeeName} proposed a Shift at ${created.locationName} on ${created.startLocalDateTime}.",
                entityType = "SHIFT_SWAP",
                entityId = UUID.fromString(created.id),
                actionPath = "/more/shift-swaps",
                metadata = mapOf("shiftId" to created.shiftId),
            )
        }

        return created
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

        val accepted =
            repository.acceptSwap(
                companyId,
                swapId,
                employeeId,
            ) ?: throw ValidationException(
                message = "Shift Swap cannot be accepted.",
            )

        notificationService.tryNotify(
            companyId = companyId,
            employeeId = requesterId,
            type = NotificationType.SHIFT_SWAP_ACCEPTED,
            title = "Shift Swap accepted",
            message =
                "${accepted.acceptedByEmployeeName ?: "A coworker"} accepted your Shift Swap. Supervisor approval is still required.",
            entityType = "SHIFT_SWAP",
            entityId = swapId,
            actionPath = "/more/shift-swaps",
            metadata = mapOf("shiftId" to accepted.shiftId),
        )

        repository.findEmployeesWithPermission(
            companyId,
            "schedule.shift_swap.approve",
        ).forEach { supervisorId ->
            if (
                supervisorId != requesterId &&
                supervisorId != employeeId
            ) {
                notificationService.tryNotify(
                    companyId = companyId,
                    employeeId = supervisorId,
                    type = NotificationType.SHIFT_SWAP_REVIEW_REQUIRED,
                    title = "Shift Swap needs review",
                    message =
                        "${accepted.requestedByEmployeeName} → ${accepted.acceptedByEmployeeName ?: "replacement"} for ${accepted.locationName}.",
                    entityType = "SHIFT_SWAP",
                    entityId = swapId,
                    actionPath = "/operations/shift-swaps",
                    metadata = mapOf("shiftId" to accepted.shiftId),
                )
            }
        }

        return accepted
    }

    suspend fun cancelSwap(
        companyId: UUID,
        swapId: UUID,
        employeeId: UUID,
    ): ShiftSwapResponse {
        val before =
            repository.findSwap(companyId, swapId)
                ?: throw NotFoundException(message = "Shift Swap not found.")

        val cancelled =
            repository.cancelSwap(
                companyId,
                swapId,
                employeeId,
            ) ?: throw ValidationException(
                message = "Shift Swap cannot be cancelled.",
            )

        val otherEmployeeId =
            before.acceptedByEmployeeId?.let(UUID::fromString)
                ?: before.proposedEmployeeId?.let(UUID::fromString)

        notificationService.tryNotify(
            companyId = companyId,
            employeeId = otherEmployeeId,
            type = NotificationType.SHIFT_SWAP_CANCELLED,
            title = "Shift Swap cancelled",
            message =
                "${before.requestedByEmployeeName} cancelled the Shift Swap for ${before.locationName}.",
            entityType = "SHIFT_SWAP",
            entityId = swapId,
            actionPath = "/more/shift-swaps",
            metadata = mapOf("shiftId" to before.shiftId),
        )

        return cancelled
    }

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

        val approved =
            repository.decideSwap(
                companyId,
                swapId,
                actorEmployeeId,
                "APPROVED",
                note.normalizedNote(),
            ) ?: throw ValidationException(
                message = "Shift Swap changed before approval completed.",
            )

        listOf(requesterId, replacementId)
            .distinct()
            .forEach { targetEmployeeId ->
                notificationService.tryNotify(
                    companyId = companyId,
                    employeeId = targetEmployeeId,
                    type = NotificationType.SHIFT_SWAP_APPROVED,
                    title = "Shift Swap approved",
                    message =
                        "${approved.locationName} on ${approved.startLocalDateTime} was updated after supervisor approval.",
                    entityType = "SHIFT_SWAP",
                    entityId = swapId,
                    actionPath = "/more/shift-swaps",
                    metadata = mapOf("shiftId" to approved.shiftId),
                )
            }

        return approved
    }

    suspend fun rejectSwap(
        companyId: UUID,
        swapId: UUID,
        actorEmployeeId: UUID,
        note: String?,
    ): ShiftSwapResponse {
        val before =
            repository.findSwap(companyId, swapId)
                ?: throw NotFoundException(message = "Shift Swap not found.")

        val rejected =
            repository.decideSwap(
                companyId,
                swapId,
                actorEmployeeId,
                "REJECTED",
                note.normalizedNote(),
            ) ?: throw ValidationException(
                message = "Only an accepted Shift Swap can be rejected.",
            )

        val recipients =
            buildList {
                add(UUID.fromString(before.requestedByEmployeeId))
                before.acceptedByEmployeeId?.let(UUID::fromString)?.let(::add)
            }.distinct()

        recipients.forEach { targetEmployeeId ->
            notificationService.tryNotify(
                companyId = companyId,
                employeeId = targetEmployeeId,
                type = NotificationType.SHIFT_SWAP_REJECTED,
                title = "Shift Swap rejected",
                message =
                    "The Shift Swap for ${rejected.locationName} on ${rejected.startLocalDateTime} was rejected by a supervisor.",
                entityType = "SHIFT_SWAP",
                entityId = swapId,
                actionPath = "/more/shift-swaps",
                metadata = mapOf("shiftId" to rejected.shiftId),
            )
        }

        return rejected
    }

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
