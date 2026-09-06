package com.modules.clientportal

import com.common.NotFoundException
import com.common.ValidationException
import com.security.PasswordHasher
import java.util.UUID

class ClientPortalAdminService(
    private val repository: ClientPortalRepository,
    private val passwordHasher: PasswordHasher,
    private val documentStorage: ClientPortalDocumentFileStorage,
) {
    companion object {
        const val MAX_DOCUMENT_BYTES:
                Long =
            25L * 1024L * 1024L

        private val categories =
            setOf(
                "CONTRACT",
                "CERTIFICATE",
                "REPORT",
                "SOP",
                "OTHER",
            )
    }

    suspend fun users(
        companyId: UUID,
        clientId: UUID,
    ) =
        repository.listUsers(
            companyId,
            clientId,
        )

    suspend fun createUser(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        request: CreateClientPortalUserRequest,
    ): ClientPortalUserResponse {
        val name =
            request.name
                .trim()
                .takeIf {
                    it.length in 2..200
                }
                ?: throw ValidationException(
                    message =
                        "Portal user name must be between 2 and 200 characters.",
                )

        val email =
            request.email
                .trim()
                .lowercase()

        if (
            !email.contains("@") ||
            email.length >
            320
        ) {
            throw ValidationException(
                message =
                    "A valid Portal user email is required.",
            )
        }

        validatePassword(
            request.password,
        )

        val permissions =
            validatePermissions(
                request.permissions,
            )

        return try {
            repository.createUser(
                companyId =
                    companyId,
                clientId =
                    clientId,
                employeeId =
                    employeeId,
                name =
                    name,
                email =
                    email,
                passwordHash =
                    passwordHasher.hash(
                        request.password,
                    ),
                permissions =
                    permissions,
            )
        } catch (
            error: Exception,
        ) {
            if (
                error.message
                    ?.contains(
                        "uq_client_portal_users_company_email",
                        ignoreCase =
                            true,
                    ) ==
                true
            ) {
                throw ValidationException(
                    message =
                        "That email already has Client Portal access for this Company.",
                )
            }

            throw error
        }
    }

    suspend fun updateUser(
        companyId: UUID,
        clientId: UUID,
        userId: UUID,
        request: UpdateClientPortalUserRequest,
    ): ClientPortalUserResponse {
        val name =
            request.name
                ?.trim()
                ?.also {
                    if (
                        it.length !in
                        2..200
                    ) {
                        throw ValidationException(
                            message =
                                "Portal user name must be between 2 and 200 characters.",
                        )
                    }
                }

        val status =
            request.status
                ?.trim()
                ?.uppercase()
                ?.also {
                    if (
                        it !in
                        setOf(
                            "ACTIVE",
                            "DISABLED",
                        )
                    ) {
                        throw ValidationException(
                            message =
                                "Portal user status must be ACTIVE or DISABLED.",
                        )
                    }
                }

        val passwordHash =
            request.password
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.let {
                    validatePassword(it)
                    passwordHasher.hash(it)
                }

        val permissions =
            request.permissions
                ?.let(
                    ::validatePermissions,
                )

        return repository.updateUser(
            companyId =
                companyId,
            clientId =
                clientId,
            userId =
                userId,
            name =
                name,
            status =
                status,
            passwordHash =
                passwordHash,
            permissions =
                permissions,
        ) ?: throw NotFoundException(
            code =
                "CLIENT_PORTAL_USER_NOT_FOUND",
            message =
                "Client Portal user was not found.",
        )
    }

    suspend fun documents(
        companyId: UUID,
        clientId: UUID,
    ) =
        repository.documents(
            companyId,
            clientId,
        )

    suspend fun uploadDocument(
        companyId: UUID,
        clientId: UUID,
        employeeId: UUID,
        titleRaw: String?,
        descriptionRaw: String?,
        categoryRaw: String?,
        originalFileNameRaw: String?,
        contentTypeRaw: String?,
        bytes: ByteArray,
    ): ClientPortalDocumentResponse {
        if (
            bytes.isEmpty() ||
            bytes.size.toLong() >
            MAX_DOCUMENT_BYTES
        ) {
            throw ValidationException(
                message =
                    "Portal document must be between 1 byte and 25 MB.",
            )
        }

        val title =
            titleRaw
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.take(250)
                ?: throw ValidationException(
                    message =
                        "Document title is required.",
                )

        val category =
            categoryRaw
                ?.trim()
                ?.uppercase()
                ?.takeIf {
                    it in categories
                }
                ?: "OTHER"

        val originalFileName =
            originalFileNameRaw
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.take(255)
                ?: "client-document"

        val contentType =
            contentTypeRaw
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: "application/octet-stream"

        val storageKey =
            "$companyId/$clientId/${UUID.randomUUID()}"

        documentStorage.save(
            storageKey,
            bytes,
        )

        return try {
            repository.createDocument(
                companyId =
                    companyId,
                clientId =
                    clientId,
                employeeId =
                    employeeId,
                title =
                    title,
                description =
                    descriptionRaw
                        ?.trim()
                        ?.takeIf {
                            it.isNotBlank()
                        },
                category =
                    category,
                originalFileName =
                    originalFileName,
                storageKey =
                    storageKey,
                mimeType =
                    contentType,
                size =
                    bytes.size.toLong(),
            )
        } catch (
            error: Throwable,
        ) {
            runCatching {
                documentStorage.delete(
                    storageKey,
                )
            }

            throw error
        }
    }

    suspend fun archiveDocument(
        companyId: UUID,
        clientId: UUID,
        documentId: UUID,
    ) {
        val file =
            repository.archiveDocument(
                companyId,
                clientId,
                documentId,
            ) ?: throw NotFoundException(
                code =
                    "CLIENT_PORTAL_DOCUMENT_NOT_FOUND",
                message =
                    "Client Portal document was not found.",
            )

        runCatching {
            documentStorage.delete(
                file.storageKey,
            )
        }
    }

    private fun validatePassword(
        password: String,
    ) {
        if (
            password.length <
            10
        ) {
            throw ValidationException(
                message =
                    "Client Portal passwords must contain at least 10 characters.",
            )
        }
    }

    private fun validatePermissions(
        values: List<String>,
    ): List<String> {
        val normalized =
            values
                .map {
                    it.trim()
                        .lowercase()
                }
                .filter {
                    it.isNotBlank()
                }
                .distinct()

        val invalid =
            normalized.filter {
                it !in
                        ClientPortalPermissions.all
            }

        if (
            invalid.isNotEmpty()
        ) {
            throw ValidationException(
                message =
                    "Invalid Client Portal permission: ${invalid.joinToString()}.",
            )
        }

        return normalized
    }
}
