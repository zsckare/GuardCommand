package com.modules.company

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.database.dbTransaction
import java.util.UUID

class CompanyService(
    private val repository: CompanyRepository,
    private val provisioningService:
    CompanyProvisioningService,
) {


    suspend fun create(
        request: CreateCompanyRequest,
    ): Company {

        val name = request.name.trim()
        val slug = request.slug
            .trim()
            .lowercase()

        if (name.isBlank()) {
            throw ValidationException(
                message = "Company name is required.",
                details = mapOf(
                    "name" to "required"
                )
            )
        }

        val tenantCode = request.tenantCode
            .trim()
            .uppercase()

        if (slug.isBlank()) {
            throw ValidationException(
                message = "Company slug is required.",
                details = mapOf(
                    "slug" to "required"
                )
            )
        }

        if (!SLUG_REGEX.matches(slug)) {
            throw ValidationException(
                message = "Company slug is invalid.",
                details = mapOf(
                    "slug" to "invalid_format"
                )
            )
        }

        if (repository.findBySlug(slug) != null) {
            throw ConflictException(
                code = "COMPANY_SLUG_ALREADY_EXISTS",
                message = "A company with this slug already exists."
            )
        }
        val password =
            request.administrator.password

        if (password.length < 12) {
            throw ValidationException(
                message = "Administrator password must contain at least 12 characters.",
                details = mapOf(
                    "administrator.password" to "min_length"
                )
            )
        }

        if (password.length > 128) {
            throw ValidationException(
                message = "Administrator password must not exceed 128 characters.",
                details = mapOf(
                    "administrator.password" to "max_length"
                )
            )
        }

        return dbTransaction {

            val company =
                repository.createInTransaction(
                    name = name,
                    slug = slug,
                    tenantCode = tenantCode,
                )

            provisioningService.provisionCompany(
                company = company,
                administrator =
                    request.administrator,
            )

            company
        }
    }

    suspend fun findById(id: UUID): Company =
        repository.findById(id)
            ?: throw NotFoundException(
                code = "COMPANY_NOT_FOUND",
                message = "The requested company does not exist."
            )

    suspend fun findAll(): List<Company> =
        repository.findAll()

    suspend fun update(
        id: UUID,
        request: UpdateCompanyRequest,
    ): Company {

        if (request.name == null && request.status == null) {
            throw ValidationException(
                message = "At least one field must be provided."
            )
        }

        val name = request.name?.trim()

        if (name != null && name.isBlank()) {
            throw ValidationException(
                message = "Company name cannot be empty.",
                details = mapOf(
                    "name" to "required"
                )
            )
        }

        val status = request.status?.let {
            try {
                CompanyStatus.valueOf(
                    it.uppercase()
                )
            } catch (_: IllegalArgumentException) {
                throw ValidationException(
                    message = "Invalid company status.",
                    details = mapOf(
                        "status" to "invalid_value"
                    )
                )
            }
        }

        return repository.update(
            id = id,
            name = name,
            status = status,
        )
            ?: throw NotFoundException(
                code = "COMPANY_NOT_FOUND",
                message = "The requested company does not exist."
            )
    }

    companion object {
        private val SLUG_REGEX =
            Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")
    }
}