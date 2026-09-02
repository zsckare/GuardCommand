package com.modules.patrols

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.client.ClientRepository
import com.modules.location.LocationRepository
import com.modules.site.SiteRepository
import java.util.UUID

/**
 * Business rules for reusable Client Patrol Templates.
 *
 * This service deliberately contains no Shift execution logic. A future
 * ShiftPatrol service will snapshot these definitions before guards execute
 * them, keeping historical patrols immutable when a template changes.
 */
class ClientPatrolService(
    private val repository: ClientPatrolRepository,
    private val clientRepository: ClientRepository,
    private val locationRepository: LocationRepository,
    private val siteRepository: SiteRepository,
) {

    suspend fun findAll(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientPatrolTemplateResponse> {
        requireClient(companyId, clientId)

        return repository
            .findAllByClient(companyId, clientId)
            .map { toResponse(it) }
    }

    suspend fun create(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        request: CreateClientPatrolTemplateRequest,
    ): ClientPatrolTemplateResponse {
        requireClient(companyId, clientId)

        val validated = validateRequest(
            companyId = companyId,
            clientId = clientId,
            name = request.name,
            description = request.description,
            checkpoints = request.checkpoints,
            assignments = request.assignments,
        )

        return toResponse(
            repository.create(
                companyId = companyId,
                clientId = clientId,
                employeeId = employeeId,
                name = validated.name,
                description = validated.description,
                checkpoints = validated.checkpoints,
                assignments = validated.assignments,
            )
        )
    }

    suspend fun update(
        companyId: UUID,
        clientId: UUID,
        templateId: UUID,
        employeeId: UUID,
        request: UpdateClientPatrolTemplateRequest,
    ): ClientPatrolTemplateResponse {
        requireClient(companyId, clientId)

        repository.findById(companyId, clientId, templateId)
            ?: throw templateNotFound()

        val status = try {
            ClientPatrolTemplateStatus.valueOf(
                request.status.trim().uppercase()
            )
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                message = "Invalid Patrol Template status.",
                details = mapOf("status" to "invalid_value"),
            )
        }

        val validated = validateRequest(
            companyId = companyId,
            clientId = clientId,
            name = request.name,
            description = request.description,
            checkpoints = request.checkpoints,
            assignments = request.assignments,
        )

        return toResponse(
            repository.update(
                companyId = companyId,
                clientId = clientId,
                templateId = templateId,
                employeeId = employeeId,
                name = validated.name,
                description = validated.description,
                status = status,
                checkpoints = validated.checkpoints,
                assignments = validated.assignments,
            ) ?: throw templateNotFound()
        )
    }

    private suspend fun validateRequest(
        companyId: UUID,
        clientId: UUID,
        name: String,
        description: String?,
        checkpoints: List<ClientPatrolCheckpointRequest>,
        assignments: List<ClientPatrolTemplateAssignmentRequest>,
    ): ValidatedPatrolRequest {
        val normalizedName = name.trim()

        if (normalizedName.isBlank()) {
            throw ValidationException(
                message = "Patrol Template name is required.",
                details = mapOf("name" to "required"),
            )
        }

        if (normalizedName.length > 200) {
            throw ValidationException(
                message = "Patrol Template name cannot exceed 200 characters.",
                details = mapOf("name" to "max_length"),
            )
        }

        if (checkpoints.isEmpty()) {
            throw ValidationException(
                message = "A Patrol Template must contain at least one checkpoint.",
                details = mapOf("checkpoints" to "required"),
            )
        }

        val validatedCheckpoints = checkpoints.mapIndexed { index, checkpoint ->
            val checkpointName = checkpoint.name.trim()

            if (checkpointName.isBlank()) {
                throw ValidationException(
                    message = "Checkpoint name is required.",
                    details = mapOf("checkpoints[$index].name" to "required"),
                )
            }

            if (checkpointName.length > 200) {
                throw ValidationException(
                    message = "Checkpoint name cannot exceed 200 characters.",
                    details = mapOf("checkpoints[$index].name" to "max_length"),
                )
            }

            ValidatedClientPatrolCheckpoint(
                name = checkpointName,
                instructions = checkpoint.instructions
                    ?.trim()
                    ?.takeIf { it.isNotBlank() },
                // The API accepts sortOrder, but we normalize it to the actual
                // array order so duplicate/gapped values never affect execution.
                sortOrder = index,
                required = checkpoint.required,
                requireNote =
                    checkpoint.requireNote,

                requirePhoto =
                    checkpoint.requirePhoto,

                requireGps =
                    checkpoint.requireGps,
            )
        }

        val validatedAssignments = validateAssignments(
            companyId = companyId,
            clientId = clientId,
            assignments = assignments,
        )

        return ValidatedPatrolRequest(
            name = normalizedName,
            description = description
                ?.trim()
                ?.takeIf { it.isNotBlank() },
            checkpoints = validatedCheckpoints,
            assignments = validatedAssignments,
        )
    }

    private suspend fun validateAssignments(
        companyId: UUID,
        clientId: UUID,
        assignments: List<ClientPatrolTemplateAssignmentRequest>,
    ): List<ValidatedClientPatrolAssignment> {
        val seen = mutableSetOf<String>()

        return assignments.mapIndexed { index, assignment ->
            val locationId = assignment.locationId
                .toUuidOrValidation("assignments[$index].locationId")

            val location = locationRepository
                .findByIdAndCompany(
                    id = locationId,
                    companyId = companyId,
                )
                ?: throw ValidationException(
                    message = "One or more Patrol Template Locations do not exist."
                )

            if (location.clientId != clientId) {
                throw ValidationException(
                    message = "Patrol Template Locations must belong to the selected client."
                )
            }

            val siteId = assignment.siteId
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.toUuidOrValidation("assignments[$index].siteId")

            if (siteId != null) {
                val site = siteRepository
                    .findByIdAndCompany(
                        id = siteId,
                        companyId = companyId,
                    )
                    ?: throw ValidationException(
                        message = "One or more Patrol Template Sites do not exist."
                    )

                if (site.locationId != locationId) {
                    throw ValidationException(
                        message = "A Patrol Template Site must belong to its selected Location."
                    )
                }
            }

            val key = "$locationId:${siteId ?: "ALL"}"
            if (!seen.add(key)) {
                throw ValidationException(
                    message = "Duplicate Patrol Template assignment."
                )
            }

            ValidatedClientPatrolAssignment(
                locationId = locationId,
                siteId = siteId,
            )
        }
    }

    private suspend fun toResponse(
        template: ClientPatrolTemplate,
    ): ClientPatrolTemplateResponse {
        val checkpoints = repository
            .findCheckpoints(template.companyId, template.id)
            .map { checkpoint ->
                ClientPatrolCheckpointResponse(
                    id = checkpoint.id.toString(),
                    name = checkpoint.name,
                    instructions = checkpoint.instructions,
                    sortOrder = checkpoint.sortOrder,
                    required = checkpoint.required,
                    requireNote =
                        checkpoint.requireNote,

                    requirePhoto =
                        checkpoint.requirePhoto,

                    requireGps =
                        checkpoint.requireGps,
                )
            }

        val assignments = repository
            .findAssignments(template.companyId, template.id)
            .map { assignment ->
                val location = locationRepository
                    .findByIdAndCompany(
                        id = assignment.locationId,
                        companyId = template.companyId,
                    )
                    ?: throw NotFoundException(
                        code = "LOCATION_NOT_FOUND",
                        message = "A Patrol Template references a missing Location.",
                    )

                val site = assignment.siteId?.let { siteId ->
                    siteRepository.findByIdAndCompany(
                        id = siteId,
                        companyId = template.companyId,
                    )
                }

                ClientPatrolTemplateAssignmentResponse(
                    locationId = location.id.toString(),
                    locationName = location.name,
                    siteId = site?.id?.toString(),
                    siteName = site?.name,
                )
            }

        return ClientPatrolTemplateResponse(
            id = template.id.toString(),
            clientId = template.clientId.toString(),
            name = template.name,
            description = template.description,
            status = template.status.name,
            checkpoints = checkpoints,
            assignments = assignments,
            createdAt = template.createdAt.toString(),
            updatedAt = template.updatedAt.toString(),
        )
    }

    private suspend fun requireClient(
        companyId: UUID,
        clientId: UUID,
    ) {
        clientRepository
            .findByIdAndCompany(
                id = clientId,
                companyId = companyId,
            )
            ?: throw NotFoundException(
                code = "CLIENT_NOT_FOUND",
                message = "The requested client does not exist.",
            )
    }

    private fun templateNotFound() =
        NotFoundException(
            code = "CLIENT_PATROL_TEMPLATE_NOT_FOUND",
            message = "The requested Patrol Template does not exist.",
        )

    private fun String.toUuidOrValidation(field: String): UUID =
        try {
            UUID.fromString(trim())
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                message = "Invalid UUID.",
                details = mapOf(field to "invalid_uuid"),
            )
        }

    private data class ValidatedPatrolRequest(
        val name: String,
        val description: String?,
        val checkpoints: List<ValidatedClientPatrolCheckpoint>,
        val assignments: List<ValidatedClientPatrolAssignment>,
    )
}
