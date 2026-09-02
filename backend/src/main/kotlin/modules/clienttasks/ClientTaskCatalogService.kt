package com.modules.clienttasks

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.client.ClientRepository
import java.util.UUID

class ClientTaskCatalogService(
    private val repository:
    ClientTaskCatalogRepository,
    private val clientRepository:
    ClientRepository,
) {

    suspend fun findAll(
        companyId: UUID,
        clientId: UUID,
    ): List<ClientTaskCatalogResponse> {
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
                it.toResponse()
            }
    }

    suspend fun create(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        request:
        CreateClientTaskCatalogRequest,
    ): ClientTaskCatalogResponse {
        requireClient(
            companyId = companyId,
            clientId = clientId,
        )

        val validated =
            validate(
                name = request.name,
                instructions =
                    request.instructions,
            )

        return repository
            .create(
                companyId = companyId,
                clientId = clientId,
                employeeId = employeeId,
                name = validated.name,
                instructions =
                    validated.instructions,
                requireNote =
                    request.requireNote,
                requirePhoto =
                    request.requirePhoto,
                requireGps =
                    request.requireGps,
            )
            .toResponse()
    }

    suspend fun update(
        companyId: UUID,
        clientId: UUID,
        taskId: UUID,
        employeeId: UUID,
        request:
        UpdateClientTaskCatalogRequest,
    ): ClientTaskCatalogResponse {
        requireClient(
            companyId = companyId,
            clientId = clientId,
        )

        repository
            .findById(
                companyId = companyId,
                clientId = clientId,
                taskId = taskId,
            )
            ?: throw taskNotFound()

        val validated =
            validate(
                name = request.name,
                instructions =
                    request.instructions,
            )

        val status =
            try {
                ClientTaskCatalogStatus.valueOf(
                    request.status
                        .trim()
                        .uppercase(),
                )
            } catch (
                _: IllegalArgumentException
            ) {
                throw ValidationException(
                    message =
                        "Invalid task catalog status.",
                    details =
                        mapOf(
                            "status" to
                                    "invalid_value",
                        ),
                )
            }

        return repository
            .update(
                companyId = companyId,
                clientId = clientId,
                taskId = taskId,
                employeeId = employeeId,
                name = validated.name,
                instructions =
                    validated.instructions,
                requireNote =
                    request.requireNote,
                requirePhoto =
                    request.requirePhoto,
                requireGps =
                    request.requireGps,
                status = status,
            )
            ?.toResponse()
            ?: throw taskNotFound()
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

    private fun validate(
        name: String,
        instructions: String?,
    ): ValidatedCatalogItem {
        val normalizedName =
            name.trim()

        if (
            normalizedName.isBlank()
        ) {
            throw ValidationException(
                message =
                    "Task name is required.",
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
                    "Task name cannot exceed 200 characters.",
                details =
                    mapOf(
                        "name" to
                                "max_length",
                    ),
            )
        }

        val normalizedInstructions =
            instructions
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }

        if (
            normalizedInstructions !=
            null &&
            normalizedInstructions.length >
            5000
        ) {
            throw ValidationException(
                message =
                    "Task instructions cannot exceed 5000 characters.",
                details =
                    mapOf(
                        "instructions" to
                                "max_length",
                    ),
            )
        }

        return ValidatedCatalogItem(
            name =
                normalizedName,
            instructions =
                normalizedInstructions,
        )
    }

    private fun taskNotFound() =
        NotFoundException(
            code =
                "CLIENT_TASK_CATALOG_NOT_FOUND",
            message =
                "The requested catalog task does not exist.",
        )

    private data class ValidatedCatalogItem(
        val name: String,
        val instructions: String?,
    )
}