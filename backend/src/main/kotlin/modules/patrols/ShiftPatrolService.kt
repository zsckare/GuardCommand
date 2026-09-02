package com.modules.patrols

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.location.LocationRepository
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftRepository
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Admin-side assignment service for Shift Patrol snapshots.
 *
 * This layer intentionally stops before guard execution. Start/complete
 * operations belong to the upcoming Mobile Patrol service.
 */
class ShiftPatrolService(
    private val shiftRepository:
    ShiftRepository,
    private val templateRepository:
    ClientPatrolRepository,
    private val repository:
    ShiftPatrolRepository,
    private val locationRepository:
    LocationRepository,
) {

    /**
     * Returns all active Patrol Templates for the Shift's Client, plus archived
     * Templates that are already assigned to this Shift.
     */
    suspend fun findOptions(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftPatrolOptionResponse> {
        val shift =
            requireShift(
                companyId = companyId,
                shiftId = shiftId,
            )

        val templates =
            templateRepository
                .findAllByClient(
                    companyId = companyId,
                    clientId = shift.clientId,
                )

        val assigned =
            repository
                .findByShift(
                    companyId = companyId,
                    shiftId = shiftId,
                )

        val assignedByTemplate =
            assigned.associateBy {
                it.sourcePatrolTemplateId
            }

        return templates
            .filter {
                    template ->
                template.status ==
                        ClientPatrolTemplateStatus.ACTIVE ||
                        template.id in
                        assignedByTemplate.keys
            }
            .map {
                    template ->
                val checkpoints =
                    templateRepository
                        .findCheckpoints(
                            companyId =
                                companyId,
                            templateId =
                                template.id,
                        )

                val scopes =
                    templateRepository
                        .findAssignments(
                            companyId =
                                companyId,
                            templateId =
                                template.id,
                        )

                val assignedPatrol =
                    assignedByTemplate[
                        template.id
                    ]

                ShiftPatrolOptionResponse(
                    templateId =
                        template.id.toString(),
                    name =
                        template.name,
                    description =
                        template.description,
                    templateStatus =
                        template.status.name,
                    checkpointCount =
                        checkpoints.size,
                    recommended =
                        scopes.any {
                                scope ->
                            scope.locationId ==
                                    shift.locationId &&
                                    (
                                            scope.siteId ==
                                                    null ||
                                                    scope.siteId ==
                                                    shift.siteId
                                            )
                        },
                    assigned =
                        assignedPatrol != null,
                    assignedPatrol =
                        assignedPatrol
                            ?.let {
                                toResponse(
                                    companyId =
                                        companyId,
                                    patrol =
                                        it,
                                )
                            },
                )
            }
            .sortedWith(
                compareByDescending<
                        ShiftPatrolOptionResponse
                        > {
                    it.assigned
                }
                    .thenByDescending {
                        it.recommended
                    }
                    .thenBy {
                        it.name
                    },
            )
    }

    suspend fun assign(
        companyId: UUID,
        shiftId: UUID,
        templateId: UUID,
        employeeId: UUID,
        request: AssignShiftPatrolRequest,
    ): ShiftPatrolResponse {
        val shift =
            requireEditableShift(
                companyId = companyId,
                shiftId = shiftId,
            )

        val template =
            templateRepository
                .findById(
                    companyId =
                        companyId,
                    clientId =
                        shift.clientId,
                    templateId =
                        templateId,
                )
                ?: throw templateNotFound()

        if (
            template.status !=
            ClientPatrolTemplateStatus.ACTIVE
        ) {
            throw ConflictException(
                code =
                    "PATROL_TEMPLATE_ARCHIVED",
                message =
                    "Archived Patrol Templates cannot be assigned to a Shift.",
            )
        }

        val existing =
            repository.findByTemplate(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                templateId =
                    templateId,
            )

        if (existing != null) {
            return toResponse(
                companyId =
                    companyId,
                patrol =
                    existing,
            )
        }

        val scheduledAt =
            parseScheduledAt(
                request.scheduledAt
            )

        validateScheduledAt(
            companyId =
                companyId,
            shift =
                shift,
            scheduledAt =
                scheduledAt,
        )

        val checkpoints =
            templateRepository
                .findCheckpoints(
                    companyId =
                        companyId,
                    templateId =
                        template.id,
                )

        if (checkpoints.isEmpty()) {
            throw ConflictException(
                code =
                    "PATROL_TEMPLATE_HAS_NO_CHECKPOINTS",
                message =
                    "A Patrol Template must contain at least one checkpoint before it can be assigned.",
            )
        }

        val patrol =
            repository.assignWithSnapshots(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                templateId =
                    template.id,
                employeeId =
                    employeeId,
                name =
                    template.name,
                description =
                    template.description,
                scheduledAt =
                    scheduledAt,
                checkpoints =
                    checkpoints.map {
                            checkpoint ->
                        ShiftPatrolCheckpointSnapshotInput(
                            sourceCheckpointId =
                                checkpoint.id,
                            name =
                                checkpoint.name,
                            instructions =
                                checkpoint.instructions,
                            sortOrder =
                                checkpoint.sortOrder,
                            required =
                                checkpoint.required,
                            requireNote =
                                checkpoint.requireNote,
                            requirePhoto =
                                checkpoint.requirePhoto,
                            requireGps =
                                checkpoint.requireGps,
                        )
                    },
            )

        return toResponse(
            companyId =
                companyId,
            patrol =
                patrol,
        )
    }

    suspend fun unassign(
        companyId: UUID,
        shiftId: UUID,
        shiftPatrolId: UUID,
    ) {
        requireEditableShift(
            companyId = companyId,
            shiftId = shiftId,
        )

        repository.findById(
            companyId =
                companyId,
            shiftId =
                shiftId,
            shiftPatrolId =
                shiftPatrolId,
        )
            ?: return

        val removed =
            repository.deleteIfPending(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                shiftPatrolId =
                    shiftPatrolId,
            )

        if (!removed) {
            throw ConflictException(
                code =
                    "SHIFT_PATROL_ALREADY_STARTED",
                message =
                    "A Patrol cannot be removed after guard execution has started.",
            )
        }
    }

    private suspend fun toResponse(
        companyId: UUID,
        patrol: ShiftPatrol,
    ): ShiftPatrolResponse {
        val checkpoints =
            repository
                .findCheckpoints(
                    companyId =
                        companyId,
                    shiftPatrolId =
                        patrol.id,
                )
                .map {
                        checkpoint ->
                    ShiftPatrolCheckpointResponse(
                        id =
                            checkpoint.id
                                .toString(),
                        name =
                            checkpoint.name,
                        instructions =
                            checkpoint.instructions,
                        sortOrder =
                            checkpoint.sortOrder,
                        required =
                            checkpoint.required,
                        requireNote =
                            checkpoint.requireNote,
                        requirePhoto =
                            checkpoint.requirePhoto,
                        requireGps =
                            checkpoint.requireGps,
                        status =
                            checkpoint.status.name,
                        completedAt =
                            checkpoint.completedAt
                                ?.toString(),
                        completionNote =
                            checkpoint.completionNote,
                        completionLatitude =
                            checkpoint.completionLatitude,
                        completionLongitude =
                            checkpoint.completionLongitude,
                    )
                }

        return ShiftPatrolResponse(
            id =
                patrol.id.toString(),
            shiftId =
                patrol.shiftId.toString(),
            sourcePatrolTemplateId =
                patrol.sourcePatrolTemplateId
                    .toString(),
            name =
                patrol.name,
            description =
                patrol.description,
            scheduledAt =
                patrol.scheduledAt
                    ?.toString(),
            status =
                patrol.status.name,
            startedAt =
                patrol.startedAt
                    ?.toString(),
            completedAt =
                patrol.completedAt
                    ?.toString(),
            checkpoints =
                checkpoints,
            assignedAt =
                patrol.assignedAt
                    .toString(),
        )
    }

    private fun parseScheduledAt(
        raw: String?,
    ): Instant? {
        val normalized =
            raw
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }
                ?: return null

        return try {
            Instant.parse(
                normalized
            )
        } catch (
            _: DateTimeParseException
        ) {
            throw ValidationException(
                message =
                    "Invalid Patrol scheduledAt timestamp.",
                details =
                    mapOf(
                        "scheduledAt" to
                                "invalid_timestamp",
                    ),
            )
        }
    }

    /**
     * A scheduled Patrol belongs inside the Shift's scheduled time window.
     * Shift times are local to the Location, so convert them with that
     * Location's timezone before comparing them to the requested Instant.
     */
    private suspend fun validateScheduledAt(
        companyId: UUID,
        shift: Shift,
        scheduledAt: Instant?,
    ) {
        if (scheduledAt == null) {
            return
        }

        val location =
            locationRepository
                .findByIdAndCompany(
                    id =
                        shift.locationId,
                    companyId =
                        companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "LOCATION_NOT_FOUND",
                    message =
                        "The Shift Location does not exist.",
                )

        val zoneId =
            location.timezone
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.let {
                        timezone ->
                    runCatching {
                        ZoneId.of(
                            timezone
                        )
                    }.getOrNull()
                }
                ?: ZoneOffset.UTC

        val shiftStart =
            shift.startLocalDateTime
                .atZone(
                    zoneId
                )
                .toInstant()

        val shiftEnd =
            shift.endLocalDateTime
                .atZone(
                    zoneId
                )
                .toInstant()

        if (
            scheduledAt.isBefore(
                shiftStart
            ) ||
            scheduledAt.isAfter(
                shiftEnd
            )
        ) {
            throw ValidationException(
                message =
                    "Patrol scheduledAt must fall within the Shift's scheduled time.",
                details =
                    mapOf(
                        "scheduledAt" to
                                "outside_shift",
                    ),
            )
        }
    }

    private suspend fun requireShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository
            .findById(
                companyId =
                    companyId,
                id =
                    shiftId,
            )
            ?: throw NotFoundException(
                code =
                    "SHIFT_NOT_FOUND",
                message =
                    "The requested Shift does not exist.",
            )

    private suspend fun requireEditableShift(
        companyId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift =
            requireShift(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
            )

        if (
            shift.lifecycleStatus ==
            ShiftLifecycleStatus.COMPLETED ||
            shift.lifecycleStatus ==
            ShiftLifecycleStatus.CANCELLED
        ) {
            throw ConflictException(
                code =
                    "SHIFT_PATROLS_READ_ONLY",
                message =
                    "Patrol assignments cannot be changed on a completed or cancelled Shift.",
            )
        }

        return shift
    }

    private fun templateNotFound() =
        NotFoundException(
            code =
                "CLIENT_PATROL_TEMPLATE_NOT_FOUND",
            message =
                "The requested Patrol Template does not exist for this Shift's client.",
        )
}
