package com.modules.clienttasks

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.client.ClientRepository
import com.modules.location.LocationRepository
import com.modules.site.SiteRepository
import java.util.UUID

class ClientTaskGroupService(
    private val repository:
    ClientTaskGroupRepository,
    private val catalogRepository:
    ClientTaskCatalogRepository,
    private val clientRepository:
    ClientRepository,
    private val locationRepository:
    LocationRepository,
    private val siteRepository:
    SiteRepository,
) {

    suspend fun findAll(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientTaskGroupResponse> {
        requireClient(
            companyId = companyId,
            clientId = clientId,
        )

        return repository
            .findAllByClient(
                companyId = companyId,
                clientId = clientId,
            )
            .map {
                toResponse(
                    group = it,
                )
            }
    }

    suspend fun create(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        request:
        CreateClientTaskGroupRequest,
    ): ClientTaskGroupResponse {
        requireClient(
            companyId = companyId,
            clientId = clientId,
        )

        val validated =
            validateRequest(
                companyId = companyId,
                clientId = clientId,
                name = request.name,
                description =
                    request.description,
                items = request.items,
                assignments =
                    request.assignments,
            )

        val group =
            repository.create(
                companyId = companyId,
                clientId = clientId,
                employeeId = employeeId,
                name = validated.name,
                description =
                    validated.description,
                items =
                    validated.items,
                assignments =
                    validated.assignments,
            )

        return toResponse(
            group = group,
        )
    }

    suspend fun update(
        companyId: UUID,
        clientId: UUID,
        groupId: UUID,
        employeeId: UUID,
        request:
        UpdateClientTaskGroupRequest,
    ): ClientTaskGroupResponse {
        requireClient(
            companyId = companyId,
            clientId = clientId,
        )

        repository.findById(
            companyId = companyId,
            clientId = clientId,
            groupId = groupId,
        )
            ?: throw groupNotFound()

        val status =
            try {
                ClientTaskGroupStatus.valueOf(
                    request.status
                        .trim()
                        .uppercase(),
                )
            } catch (
                _: IllegalArgumentException
            ) {
                throw ValidationException(
                    message =
                        "Invalid task group status.",
                    details =
                        mapOf(
                            "status" to
                                    "invalid_value",
                        ),
                )
            }

        val validated =
            validateRequest(
                companyId = companyId,
                clientId = clientId,
                name = request.name,
                description =
                    request.description,
                items = request.items,
                assignments =
                    request.assignments,
            )

        val group =
            repository.update(
                companyId = companyId,
                clientId = clientId,
                groupId = groupId,
                employeeId = employeeId,
                name = validated.name,
                description =
                    validated.description,
                status = status,
                items =
                    validated.items,
                assignments =
                    validated.assignments,
            )
                ?: throw groupNotFound()

        return toResponse(
            group = group,
        )
    }

    private suspend fun validateRequest(
        companyId: UUID,
        clientId: UUID,
        name: String,
        description: String?,
        items:
        List<ClientTaskGroupItemRequest>,
        assignments:
        List<ClientTaskGroupAssignmentRequest>,
    ): ValidatedGroupRequest {
        val normalizedName =
            name.trim()

        if (
            normalizedName.isBlank()
        ) {
            throw ValidationException(
                message =
                    "Task group name is required.",
                details =
                    mapOf(
                        "name" to
                                "required",
                    ),
            )
        }

        if (
            normalizedName.length >
            200
        ) {
            throw ValidationException(
                message =
                    "Task group name cannot exceed 200 characters.",
                details =
                    mapOf(
                        "name" to
                                "max_length",
                    ),
            )
        }

        val normalizedDescription =
            description
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }

        if (
            normalizedDescription !=
            null &&
            normalizedDescription.length >
            5000
        ) {
            throw ValidationException(
                message =
                    "Task group description cannot exceed 5000 characters.",
            )
        }

        val validatedItems =
            validateItems(
                companyId = companyId,
                clientId = clientId,
                items = items,
            )

        val validatedAssignments =
            validateAssignments(
                companyId = companyId,
                clientId = clientId,
                assignments =
                    assignments,
            )

        return ValidatedGroupRequest(
            name =
                normalizedName,
            description =
                normalizedDescription,
            items =
                validatedItems,
            assignments =
                validatedAssignments,
        )
    }

    private suspend fun validateItems(
        companyId: UUID,
        clientId: UUID,
        items:
        List<ClientTaskGroupItemRequest>,
    ): List<ValidatedClientTaskGroupItem> {
        val seen =
            mutableSetOf<UUID>()

        return items
            .sortedBy {
                it.sortOrder
            }
            .mapIndexed {
                    index,
                    item ->

                val taskId =
                    item.taskId
                        .toUuidOrValidation(
                            "items[$index].taskId"
                        )

                if (
                    !seen.add(
                        taskId
                    )
                ) {
                    throw ValidationException(
                        message =
                            "A task can only appear once in a Task Group.",
                    )
                }

                val catalogTask =
                    catalogRepository
                        .findById(
                            companyId =
                                companyId,
                            clientId =
                                clientId,
                            taskId =
                                taskId,
                        )
                        ?: throw ValidationException(
                            message =
                                "One or more Task Group items do not belong to this client.",
                        )

                if (
                    catalogTask.status ==
                    ClientTaskCatalogStatus.ARCHIVED
                ) {
                    throw ValidationException(
                        message =
                            "Archived catalog tasks cannot be added to an active Task Group.",
                    )
                }

                if (
                    item.dueOffsetMinutes !=
                    null &&
                    item.dueOffsetMinutes <
                    0
                ) {
                    throw ValidationException(
                        message =
                            "Task due offset cannot be negative.",
                    )
                }

                ValidatedClientTaskGroupItem(
                    taskCatalogId =
                        taskId,
                    sortOrder =
                        index,
                    dueOffsetMinutes =
                        item.dueOffsetMinutes,
                    required =
                        item.required,
                )
            }
    }

    private suspend fun validateAssignments(
        companyId: UUID,
        clientId: UUID,
        assignments:
        List<ClientTaskGroupAssignmentRequest>,
    ): List<ValidatedClientTaskGroupAssignment> {
        val seen =
            mutableSetOf<String>()

        return assignments
            .mapIndexed {
                    index,
                    assignment ->

                val locationId =
                    assignment.locationId
                        .toUuidOrValidation(
                            "assignments[$index].locationId"
                        )

                val location =
                    locationRepository
                        .findByIdAndCompany(
                            id =
                                locationId,
                            companyId =
                                companyId,
                        )
                        ?: throw ValidationException(
                            message =
                                "One or more Task Group Locations do not exist.",
                        )

                if (
                    location.clientId !=
                    clientId
                ) {
                    throw ValidationException(
                        message =
                            "Task Group Locations must belong to the selected client.",
                    )
                }

                val siteId =
                    assignment.siteId
                        ?.trim()
                        ?.takeIf {
                            it.isNotBlank()
                        }
                        ?.toUuidOrValidation(
                            "assignments[$index].siteId"
                        )

                if (
                    siteId != null
                ) {
                    val site =
                        siteRepository
                            .findByIdAndCompany(
                                id =
                                    siteId,
                                companyId =
                                    companyId,
                            )
                            ?: throw ValidationException(
                                message =
                                    "One or more Task Group Sites do not exist.",
                            )

                    if (
                        site.locationId !=
                        locationId
                    ) {
                        throw ValidationException(
                            message =
                                "A Task Group Site must belong to its selected Location.",
                        )
                    }
                }

                val key =
                    "$locationId:${siteId ?: "ALL"}"

                if (
                    !seen.add(
                        key
                    )
                ) {
                    throw ValidationException(
                        message =
                            "Duplicate Task Group assignment.",
                    )
                }

                ValidatedClientTaskGroupAssignment(
                    locationId =
                        locationId,
                    siteId =
                        siteId,
                )
            }
    }

    private suspend fun toResponse(
        group: ClientTaskGroup,
    ): ClientTaskGroupResponse {
        val items =
            repository.findItems(
                companyId =
                    group.companyId,
                groupId =
                    group.id,
            )

        val itemResponses =
            items.map {
                    item ->
                val catalogTask =
                    catalogRepository
                        .findById(
                            companyId =
                                group.companyId,
                            clientId =
                                group.clientId,
                            taskId =
                                item.taskCatalogId,
                        )
                        ?: throw NotFoundException(
                            code =
                                "CLIENT_TASK_CATALOG_NOT_FOUND",
                            message =
                                "A Task Group references a missing catalog task.",
                        )

                ClientTaskGroupItemResponse(
                    taskId =
                        catalogTask.id
                            .toString(),
                    taskName =
                        catalogTask.name,
                    taskInstructions =
                        catalogTask.instructions,
                    sortOrder =
                        item.sortOrder,
                    dueOffsetMinutes =
                        item.dueOffsetMinutes,
                    required =
                        item.required,
                )
            }

        val assignments =
            repository.findAssignments(
                companyId =
                    group.companyId,
                groupId =
                    group.id,
            )

        val assignmentResponses =
            assignments.map {
                    assignment ->
                val location =
                    locationRepository
                        .findByIdAndCompany(
                            id =
                                assignment.locationId,
                            companyId =
                                group.companyId,
                        )
                        ?: throw NotFoundException(
                            code =
                                "LOCATION_NOT_FOUND",
                            message =
                                "A Task Group references a missing Location.",
                        )

                val site =
                    assignment.siteId
                        ?.let {
                                siteId ->
                            siteRepository
                                .findByIdAndCompany(
                                    id =
                                        siteId,
                                    companyId =
                                        group.companyId,
                                )
                        }

                ClientTaskGroupAssignmentResponse(
                    locationId =
                        location.id
                            .toString(),
                    locationName =
                        location.name,
                    siteId =
                        site?.id
                            ?.toString(),
                    siteName =
                        site?.name,
                )
            }

        return ClientTaskGroupResponse(
            id =
                group.id.toString(),
            clientId =
                group.clientId.toString(),
            name =
                group.name,
            description =
                group.description,
            status =
                group.status.name,
            items =
                itemResponses,
            assignments =
                assignmentResponses,
            createdAt =
                group.createdAt.toString(),
            updatedAt =
                group.updatedAt.toString(),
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
                code =
                    "CLIENT_NOT_FOUND",
                message =
                    "The requested client does not exist.",
            )
    }

    private fun groupNotFound() =
        NotFoundException(
            code =
                "CLIENT_TASK_GROUP_NOT_FOUND",
            message =
                "The requested Task Group does not exist.",
        )

    private data class ValidatedGroupRequest(
        val name: String,
        val description: String?,
        val items:
        List<ValidatedClientTaskGroupItem>,
        val assignments:
        List<ValidatedClientTaskGroupAssignment>,
    )
}

private fun String.toUuidOrValidation(
    field: String,
): UUID =
    try {
        UUID.fromString(
            this
        )
    } catch (
        _: IllegalArgumentException
    ) {
        throw ValidationException(
            message =
                "Invalid $field.",
            details =
                mapOf(
                    field to
                            "invalid_format",
                ),
        )
    }
