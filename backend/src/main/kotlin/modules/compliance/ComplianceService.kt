package com.modules.compliance

import com.common.ValidationException
import java.time.LocalDate
import java.util.UUID

class ComplianceService(
    private val repository: ComplianceRepository,
    private val fileStorage: ComplianceCredentialFileStorage,
) {
    companion object {
        const val MAX_DOCUMENT_BYTES: Long = 10L * 1024L * 1024L

        private val ALLOWED_CONTENT_TYPES =
            setOf(
                "application/pdf",
                "image/jpeg",
                "image/png",
            )
    }
    suspend fun listTypes(companyId: UUID) = repository.listTypes(companyId)

    suspend fun createType(companyId: UUID, request: CreateCredentialTypeRequest): CredentialTypeResponse {
        val name = request.name.trim()
        if (name.isBlank()) throw ValidationException(message = "Credential Type name is required.")
        if (request.warningDaysBeforeExpiration !in 0..3650) throw ValidationException(message = "warningDaysBeforeExpiration must be between 0 and 3650.")
        return try {
            repository.createType(companyId, name, request.description?.trim()?.takeIf { it.isNotBlank() }, request.requiresExpiration, request.warningDaysBeforeExpiration)
        } catch (error: Exception) {
            throw ValidationException(message = error.message ?: "Unable to create Credential Type.")
        }
    }

    suspend fun listEmployeeCredentials(companyId: UUID, employeeId: UUID) = repository.listEmployeeCredentials(companyId, employeeId)

    suspend fun createEmployeeCredential(
        companyId: UUID,
        actorEmployeeId: UUID,
        request: CreateEmployeeCredentialRequest,
    ): EmployeeCredentialResponse {
        val status = request.status.trim().uppercase()
        if (status !in setOf("ACTIVE", "SUSPENDED")) throw ValidationException(message = "status must be ACTIVE or SUSPENDED.")
        val issued = request.issuedDate.optionalDate("issuedDate")
        val expiration = request.expirationDate.optionalDate("expirationDate")
        if (issued != null && expiration != null && expiration.isBefore(issued)) throw ValidationException(message = "expirationDate cannot be before issuedDate.")
        return try {
            repository.createEmployeeCredential(
                companyId = companyId,
                actorEmployeeId = actorEmployeeId,
                employeeId = request.employeeId.uuid("employeeId"),
                credentialTypeId = request.credentialTypeId.uuid("credentialTypeId"),
                credentialNumber = request.credentialNumber.clean(),
                issuedDate = issued,
                expirationDate = expiration,
                issuingAuthority = request.issuingAuthority.clean(),
                status = status,
                notes = request.notes.clean(),
            )
        } catch (error: IllegalArgumentException) {
            throw ValidationException(message = error.message ?: "Unable to create employee credential.")
        }
    }

    suspend fun uploadCredentialDocument(
        companyId: UUID,
        credentialId: UUID,
        originalFileName: String?,
        contentType: String?,
        bytes: ByteArray,
    ): EmployeeCredentialResponse {
        if (
            bytes.isEmpty() ||
            bytes.size.toLong() >
            MAX_DOCUMENT_BYTES
        ) {
            throw ValidationException(
                message =
                    "Credential document must be between 1 byte and 10 MB.",
            )
        }

        val normalizedType =
            contentType
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()

        if (
            normalizedType !in
            ALLOWED_CONTENT_TYPES
        ) {
            throw ValidationException(
                message =
                    "Credential documents must be PDF, JPEG, or PNG.",
            )
        }

        val safeName =
            originalFileName
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.take(255)
                ?: "credential-document"

        val existing =
            repository.findCredentialDocument(
                companyId,
                credentialId,
            ) ?: throw ValidationException(
                message =
                    "Employee Credential not found.",
            )

        val storageKey =
            "${companyId}/${credentialId}/${UUID.randomUUID()}"

        try {
            fileStorage.save(
                storageKey,
                bytes,
            )

            val updated =
                repository.attachCredentialDocument(
                    companyId = companyId,
                    credentialId = credentialId,
                    storageKey = storageKey,
                    originalFileName = safeName,
                    contentType =
                        requireNotNull(
                            normalizedType,
                        ),
                ) ?: throw ValidationException(
                    message =
                        "Employee Credential not found.",
                )

            existing.storageKey
                ?.takeIf {
                    it != storageKey
                }
                ?.let {
                    runCatching {
                        fileStorage.delete(it)
                    }
                }

            return updated
        } catch (error: Throwable) {
            runCatching {
                fileStorage.delete(
                    storageKey,
                )
            }
            throw error
        }
    }

    suspend fun downloadCredentialDocument(
        companyId: UUID,
        credentialId: UUID,
    ): CredentialDocumentDownload {
        val record =
            repository.findCredentialDocument(
                companyId,
                credentialId,
            ) ?: throw ValidationException(
                message =
                    "Employee Credential not found.",
            )

        val storageKey =
            record.storageKey
                ?: throw ValidationException(
                    message =
                        "This Credential has no document.",
                )

        return try {
            CredentialDocumentDownload(
                fileName =
                    record.originalFileName
                        ?: "credential-document",
                contentType =
                    record.contentType
                        ?: "application/octet-stream",
                bytes =
                    fileStorage.read(
                        storageKey,
                    ),
            )
        } catch (_: Exception) {
            throw ValidationException(
                message =
                    "Credential document could not be read.",
            )
        }
    }

    suspend fun removeCredentialDocument(
        companyId: UUID,
        credentialId: UUID,
    ): EmployeeCredentialResponse {
        val existing =
            repository.findCredentialDocument(
                companyId,
                credentialId,
            ) ?: throw ValidationException(
                message =
                    "Employee Credential not found.",
            )

        val updated =
            repository.clearCredentialDocument(
                companyId,
                credentialId,
            ) ?: throw ValidationException(
                message =
                    "Employee Credential not found.",
            )

        existing.storageKey?.let {
            runCatching {
                fileStorage.delete(it)
            }
        }

        return updated
    }

    suspend fun listRequirements(companyId: UUID, locationId: UUID?, siteId: UUID?) = repository.listRequirements(companyId, locationId, siteId)

    suspend fun createRequirement(companyId: UUID, actorEmployeeId: UUID, request: CreateAssignmentRequirementRequest): AssignmentRequirementResponse {
        val locationId = request.locationId?.takeIf { it.isNotBlank() }?.uuid("locationId")
        val siteId = request.siteId?.takeIf { it.isNotBlank() }?.uuid("siteId")
        if (locationId == null && siteId == null) throw ValidationException(message = "A Location or Site is required.")
        val level = request.requirementLevel.trim().uppercase()
        if (level !in setOf("REQUIRED", "OPTIONAL")) throw ValidationException(message = "requirementLevel must be REQUIRED or OPTIONAL.")
        return try {
            repository.createRequirement(companyId, actorEmployeeId, request.credentialTypeId.uuid("credentialTypeId"), locationId, siteId, level)
        } catch (error: Exception) {
            throw ValidationException(message = error.message ?: "Unable to create assignment requirement.")
        }
    }

    suspend fun missingRequiredCredentials(companyId: UUID, employeeId: UUID, locationId: UUID, siteId: UUID?, shiftDate: LocalDate) =
        repository.missingRequiredCredentials(companyId, employeeId, locationId, siteId, shiftDate)

    suspend fun dashboard(companyId: UUID) = repository.dashboard(companyId)
}

private fun String.uuid(field: String): UUID = try { UUID.fromString(trim()) } catch (_: Exception) { throw ValidationException(message = "$field must be a valid UUID.") }
private fun String?.optionalDate(field: String): LocalDate? = this?.takeIf { it.isNotBlank() }?.let { try { LocalDate.parse(it.trim()) } catch (_: Exception) { throw ValidationException(message = "$field must use YYYY-MM-DD format.") } }
private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotBlank() }
