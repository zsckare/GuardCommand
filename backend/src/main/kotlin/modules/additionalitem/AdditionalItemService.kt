package com.modules.additionalitem

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import java.util.UUID

class AdditionalItemService(
    private val repository: AdditionalItemRepository,
) {
    suspend fun findAll(companyId: UUID): List<AdditionalItem> = repository.findAll(companyId)

    suspend fun findById(companyId: UUID, id: UUID): AdditionalItem =
        repository.findByIdAndCompany(id, companyId)
            ?: throw NotFoundException(
                code = "ADDITIONAL_ITEM_NOT_FOUND",
                message = "The requested Additional Item does not exist.",
            )

    suspend fun create(companyId: UUID, request: CreateAdditionalItemRequest): AdditionalItem {
        val name = validateName(request.name)
        val description = normalizeDescription(request.description)

        if (repository.existsByName(companyId, name)) {
            throw ConflictException(
                code = "ADDITIONAL_ITEM_ALREADY_EXISTS",
                message = "An Additional Item with this name already exists.",
            )
        }

        return repository.create(companyId, name, description)
    }

    suspend fun update(companyId: UUID, id: UUID, request: UpdateAdditionalItemRequest): AdditionalItem {
        findById(companyId, id)

        if (request.name == null && request.description == null) {
            throw ValidationException(message = "At least one field must be provided.")
        }

        val name = request.name?.let(::validateName)
        val description = request.description?.let(::normalizeDescription)

        if (name != null && repository.existsByName(companyId, name, id)) {
            throw ConflictException(
                code = "ADDITIONAL_ITEM_ALREADY_EXISTS",
                message = "An Additional Item with this name already exists.",
            )
        }

        return repository.update(
            id = id,
            companyId = companyId,
            name = name,
            description = description,
            updateDescription = request.description != null,
        ) ?: throw NotFoundException(
            code = "ADDITIONAL_ITEM_NOT_FOUND",
            message = "The requested Additional Item does not exist.",
        )
    }

    private fun validateName(value: String): String {
        val name = value.trim()
        if (name.isBlank()) throw ValidationException(message = "Additional Item name is required.")
        if (name.length > 150) throw ValidationException(message = "Additional Item name is too long.")
        return name
    }

    private fun normalizeDescription(value: String?): String? {
        val description = value?.trim()?.takeIf { it.isNotBlank() }
        if (description != null && description.length > 500) {
            throw ValidationException(message = "Additional Item description is too long.")
        }
        return description
    }
}
