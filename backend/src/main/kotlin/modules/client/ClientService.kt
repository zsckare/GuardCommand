package com.modules.client

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchRepository
import com.modules.company.CompanyRepository
import com.modules.employee.branchaccess.EmployeeBranchAccessRepository
import java.util.UUID

class ClientService(
    private val repository: ClientRepository,
    private val companyRepository: CompanyRepository,
    private val branchRepository: BranchRepository,
    private val branchAccessRepository:
    EmployeeBranchAccessRepository,
) {

    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        request: CreateClientRequest,
    ): Client {

        companyRepository.findById(
            companyId
        ) ?: throw NotFoundException(
            code = "COMPANY_NOT_FOUND",
            message =
                "The requested company does not exist.",
        )

        val code =
            normalizeCode(
                request.code
            )

        val name =
            request.name.trim()

        validateCode(code)
        validateName(name)

        val contactEmail =
            normalizeEmail(
                request.contactEmail
            )

        val billingEmail =
            normalizeEmail(
                request.billingEmail
            )

        contactEmail?.let {
            validateEmail(it)
        }

        billingEmail?.let {
            validateEmail(it)
        }

        val branchId =
            request.branchId
                .toUUIDOrThrow(
                    "branchId"
                )

        branchRepository
            .findByIdAndCompany(
                id = branchId,
                companyId = companyId,
            )
            ?: throw NotFoundException(
                code =
                    "BRANCH_NOT_FOUND",
                message =
                    "The requested branch does not exist.",
            )

        requireBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = branchId,
        )

        if (
            repository.findByCode(
                companyId = companyId,
                code = code,
            ) != null
        ) {
            throw ConflictException(
                code =
                    "CLIENT_CODE_ALREADY_EXISTS",
                message =
                    "A client with this code already exists.",
            )
        }

        return repository.create(
            companyId = companyId,
            branchId = branchId,
            code = code,
            name = name,

            contactName =
                normalizeOptionalText(
                    request.contactName
                ),

            contactEmail =
                contactEmail,

            contactPhone =
                normalizeOptionalText(
                    request.contactPhone
                ),

            billingEmail =
                billingEmail,

            address =
                normalizeOptionalText(
                    request.address
                ),

            aptSuite =
                normalizeOptionalText(
                    request.aptSuite
                ),
        )
    }

    suspend fun findAllByCompany(
        companyId: UUID,
        employeeId: UUID,
    ): List<ClientResponse> {

        val branchIds =
            branchAccessRepository
                .findBranchIdsByEmployee(
                    companyId = companyId,
                    employeeId = employeeId,
                )

        return repository
            .findAllByCompanyAndBranches(
                companyId = companyId,
                branchIds = branchIds,
            )
            .map {
                it.toResponse()
            }
    }

    suspend fun findById(
        companyId: UUID,
        employeeId: UUID,
        clientId: UUID,
    ): ClientResponse {

        val client =
            repository
                .findByIdAndCompany(
                    id = clientId,
                    companyId = companyId,
                )
                ?: throw clientNotFound()

        requireBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = client.branchId,
        )

        return client.toResponse()
    }

    suspend fun update(
        companyId: UUID,
        employeeId: UUID,
        id: UUID,
        request: UpdateClientRequest,
    ): Client {

        val current =
            repository
                .findByIdAndCompany(
                    id = id,
                    companyId = companyId,
                )
                ?: throw clientNotFound()

        requireBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = current.branchId,
        )

        if (
            request.branchId == null &&
            request.code == null &&
            request.name == null &&
            request.status == null &&
            request.contactName == null &&
            request.contactEmail == null &&
            request.contactPhone == null &&
            request.billingEmail == null &&
            request.address == null &&
            request.aptSuite == null
        ) {
            throw ValidationException(
                message =
                    "At least one field must be provided.",
            )
        }

        val branchId =
            request.branchId
                ?.toUUIDOrThrow(
                    "branchId"
                )

        if (branchId != null) {
            branchRepository
                .findByIdAndCompany(
                    id = branchId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "BRANCH_NOT_FOUND",
                    message =
                        "The requested branch does not exist.",
                )

            requireBranchAccess(
                companyId = companyId,
                employeeId = employeeId,
                branchId = branchId,
            )
        }

        val code =
            request.code?.let {
                normalizeCode(it)
            }

        code?.let {
            validateCode(it)

            val existing =
                repository.findByCode(
                    companyId = companyId,
                    code = it,
                )

            if (
                existing != null &&
                existing.id != id
            ) {
                throw ConflictException(
                    code =
                        "CLIENT_CODE_ALREADY_EXISTS",
                    message =
                        "A client with this code already exists.",
                )
            }
        }

        val name =
            request.name
                ?.trim()

        name?.let {
            validateName(it)
        }

        val contactEmail =
            request.contactEmail
                ?.let {
                    normalizeEmail(it)
                }

        contactEmail?.let {
            validateEmail(it)
        }

        val billingEmail =
            request.billingEmail
                ?.let {
                    normalizeEmail(it)
                }

        billingEmail?.let {
            validateEmail(it)
        }

        val status =
            request.status?.let {
                parseStatus(it)
            }

        return repository.update(
            id = current.id,
            companyId = companyId,
            branchId = branchId,
            code = code,
            name = name,
            status = status,

            contactName =
                request.contactName?.let {
                    normalizeOptionalText(it)
                },

            contactEmail =
                contactEmail,

            contactPhone =
                request.contactPhone?.let {
                    normalizeOptionalText(it)
                },

            billingEmail =
                billingEmail,

            address =
                request.address?.let {
                    normalizeOptionalText(it)
                },

            aptSuite =
                request.aptSuite?.let {
                    normalizeOptionalText(it)
                },
        ) ?: throw clientNotFound()
    }

    private suspend fun requireBranchAccess(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID?,
    ) {
        if (branchId == null) {
            throw clientNotFound()
        }

        val branchIds =
            branchAccessRepository
                .findBranchIdsByEmployee(
                    companyId = companyId,
                    employeeId = employeeId,
                )

        if (branchId !in branchIds) {
            /*
             * Return 404 rather than 403 so we
             * don't reveal that a client from
             * another branch exists.
             */
            throw clientNotFound()
        }
    }

    private fun normalizeCode(
        value: String,
    ): String =
        value
            .trim()
            .uppercase()

    private fun validateCode(
        value: String,
    ) {
        if (value.isBlank()) {
            throw ValidationException(
                message =
                    "Client code is required.",
                details = mapOf(
                    "code" to "required"
                ),
            )
        }

        if (value.length > 50) {
            throw ValidationException(
                message =
                    "Client code is too long.",
                details = mapOf(
                    "code" to "max_length"
                ),
            )
        }

        if (!CODE_REGEX.matches(value)) {
            throw ValidationException(
                message =
                    "Client code contains invalid characters.",
                details = mapOf(
                    "code" to
                            "invalid_format"
                ),
            )
        }
    }

    private fun validateName(
        value: String,
    ) {
        if (value.isBlank()) {
            throw ValidationException(
                message =
                    "Client name is required.",
                details = mapOf(
                    "name" to "required"
                ),
            )
        }

        if (value.length > 200) {
            throw ValidationException(
                message =
                    "Client name is too long.",
                details = mapOf(
                    "name" to
                            "max_length"
                ),
            )
        }
    }

    private fun parseStatus(
        value: String,
    ): ClientStatus =
        try {
            ClientStatus.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid client status.",
                details = mapOf(
                    "status" to
                            "invalid_value"
                ),
            )
        }

    private fun normalizeEmail(
        value: String?,
    ): String? =
        value
            ?.trim()
            ?.lowercase()
            ?.takeIf {
                it.isNotEmpty()
            }

    private fun normalizeOptionalText(
        value: String?,
    ): String? =
        value
            ?.trim()
            ?.takeIf {
                it.isNotEmpty()
            }

    private fun validateEmail(
        value: String,
    ) {
        if (!EMAIL_REGEX.matches(value)) {
            throw ValidationException(
                message =
                    "Invalid email address.",
                details = mapOf(
                    "email" to
                            "invalid_format"
                ),
            )
        }
    }

    private fun clientNotFound() =
        NotFoundException(
            code =
                "CLIENT_NOT_FOUND",
            message =
                "The requested client does not exist.",
        )

    companion object {
        private val EMAIL_REGEX =
            Regex(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
            )

        private val CODE_REGEX =
            Regex(
                "^[A-Z0-9_-]+$"
            )
    }

    private fun String.toUUIDOrThrow(
        field: String,
    ): UUID =
        try {
            UUID.fromString(this)
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "$field must be a valid UUID.",
            )
        }
}