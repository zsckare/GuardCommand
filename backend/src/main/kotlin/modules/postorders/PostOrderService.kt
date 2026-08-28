package com.modules.postorders

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.client.ClientRepository
import com.modules.location.LocationRepository
import java.util.UUID

class PostOrderService(
    private val repository: PostOrderRepository,
    private val clientRepository: ClientRepository,
    private val locationRepository: LocationRepository,
    private val fileStorage: PostOrderFileStorage,
) {
    companion object {
        const val MAX_PDF_BYTES:
                Long =
            25L * 1024L * 1024L
    }

    suspend fun findAllByClient(
        companyId: UUID,
        clientId: UUID,
    ): List<PostOrderWithVersions> {
        requireClient(
            companyId = companyId,
            clientId = clientId,
        )

        return repository.findAllByClient(
            companyId = companyId,
            clientId = clientId,
        )
    }

    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        clientId: UUID,
        locationId: UUID,
        title: String,
        notes: String?,
        originalFileName: String,
        contentType: String?,
        bytes: ByteArray,
    ): PostOrderWithVersions {
        requireClient(
            companyId = companyId,
            clientId = clientId,
        )

        requireLocation(
            companyId = companyId,
            clientId = clientId,
            locationId = locationId,
        )

        val normalizedTitle =
            normalizeTitle(title)

        val normalizedFileName =
            validatePdf(
                originalFileName =
                    originalFileName,
                contentType =
                    contentType,
                bytes =
                    bytes,
            )

        val postOrderId =
            UUID.randomUUID()

        val versionId =
            UUID.randomUUID()

        val storageKey =
            buildStorageKey(
                companyId =
                    companyId,
                clientId =
                    clientId,
                locationId =
                    locationId,
                postOrderId =
                    postOrderId,
                versionId =
                    versionId,
            )

        /*
         * Persist the immutable file first. If database creation fails, the
         * file is harmless orphaned data and can later be garbage-collected.
         * We never create a DB version that points to a missing PDF.
         */
        fileStorage.save(
            storageKey = storageKey,
            bytes = bytes,
        )

        return repository
            .createWithInitialVersion(
                id = postOrderId,
                versionId = versionId,
                companyId = companyId,
                clientId = clientId,
                locationId = locationId,
                title = normalizedTitle,
                originalFileName =
                    normalizedFileName,
                storageKey = storageKey,
                fileSizeBytes =
                    bytes.size.toLong(),
                mimeType =
                    "application/pdf",
                notes =
                    normalizeNotes(notes),
                employeeId = employeeId,
            )
    }

    suspend fun addVersion(
        companyId: UUID,
        employeeId: UUID,
        postOrderId: UUID,
        notes: String?,
        originalFileName: String,
        contentType: String?,
        bytes: ByteArray,
    ): PostOrderWithVersions {
        val postOrder =
            repository.findById(
                companyId = companyId,
                id = postOrderId,
            )
                ?: throw NotFoundException(
                    code =
                        "POST_ORDER_NOT_FOUND",
                    message =
                        "The requested Post Order does not exist.",
                )

        if (
            postOrder.status !=
            PostOrderStatus.ACTIVE
        ) {
            throw ValidationException(
                message =
                    "Archived Post Orders cannot receive new versions.",
            )
        }

        val normalizedFileName =
            validatePdf(
                originalFileName =
                    originalFileName,
                contentType =
                    contentType,
                bytes =
                    bytes,
            )

        val versionNumber =
            repository.nextVersionNumber(
                postOrderId
            )

        val versionId =
            UUID.randomUUID()

        val storageKey =
            buildStorageKey(
                companyId =
                    companyId,
                clientId =
                    postOrder.clientId,
                locationId =
                    postOrder.locationId,
                postOrderId =
                    postOrder.id,
                versionId =
                    versionId,
            )

        fileStorage.save(
            storageKey = storageKey,
            bytes = bytes,
        )

        return repository.addVersion(
            postOrderId =
                postOrder.id,
            versionId =
                versionId,
            versionNumber =
                versionNumber,
            originalFileName =
                normalizedFileName,
            storageKey =
                storageKey,
            fileSizeBytes =
                bytes.size.toLong(),
            mimeType =
                "application/pdf",
            notes =
                normalizeNotes(notes),
            employeeId =
                employeeId,
        )
    }

    suspend fun readVersionFile(
        companyId: UUID,
        postOrderId: UUID,
        versionId: UUID,
    ): Pair<PostOrderVersion, ByteArray> {
        val version =
            repository.findVersion(
                companyId = companyId,
                postOrderId = postOrderId,
                versionId = versionId,
            )
                ?: throw NotFoundException(
                    code =
                        "POST_ORDER_VERSION_NOT_FOUND",
                    message =
                        "The requested Post Order version does not exist.",
                )

        return version to
                fileStorage.read(
                    version.storageKey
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
                message =
                    "The requested client does not exist.",
            )
    }

    private suspend fun requireLocation(
        companyId: UUID,
        clientId: UUID,
        locationId: UUID,
    ) {
        val location =
            locationRepository
                .findByIdAndCompany(
                    id = locationId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "LOCATION_NOT_FOUND",
                    message =
                        "The requested location does not exist.",
                )

        if (
            location.clientId !=
            clientId
        ) {
            throw ValidationException(
                message =
                    "The selected location does not belong to this client.",
                details =
                    mapOf(
                        "locationId" to
                                "wrong_client",
                    ),
            )
        }
    }

    private fun normalizeTitle(
        value: String,
    ): String {
        val title =
            value.trim()

        if (title.isBlank()) {
            throw ValidationException(
                message =
                    "Post Order title is required.",
                details =
                    mapOf(
                        "title" to "required"
                    ),
            )
        }

        if (title.length > 200) {
            throw ValidationException(
                message =
                    "Post Order title cannot exceed 200 characters.",
                details =
                    mapOf(
                        "title" to "too_long"
                    ),
            )
        }

        return title
    }

    private fun normalizeNotes(
        value: String?,
    ): String? =
        value
            ?.trim()
            ?.takeIf {
                it.isNotBlank()
            }
            ?.also {
                if (it.length > 1000) {
                    throw ValidationException(
                        message =
                            "Version notes cannot exceed 1000 characters.",
                        details =
                            mapOf(
                                "notes" to
                                        "too_long",
                            ),
                    )
                }
            }

    private fun validatePdf(
        originalFileName: String,
        contentType: String?,
        bytes: ByteArray,
    ): String {
        val fileName =
            originalFileName
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .trim()

        if (
            !fileName.endsWith(
                ".pdf",
                ignoreCase = true,
            )
        ) {
            throw ValidationException(
                message =
                    "Only PDF Post Orders are supported.",
                details =
                    mapOf(
                        "file" to
                                "pdf_required",
                    ),
            )
        }

        if (
            contentType != null &&
            contentType.lowercase() !=
            "application/pdf"
        ) {
            throw ValidationException(
                message =
                    "Only application/pdf files are supported.",
                details =
                    mapOf(
                        "file" to
                                "invalid_content_type",
                    ),
            )
        }

        if (bytes.isEmpty()) {
            throw ValidationException(
                message =
                    "The PDF file is empty.",
                details =
                    mapOf(
                        "file" to "empty",
                    ),
            )
        }

        if (
            bytes.size.toLong() >
            MAX_PDF_BYTES
        ) {
            throw ValidationException(
                message =
                    "PDF files cannot exceed 25 MB.",
                details =
                    mapOf(
                        "file" to
                                "too_large",
                    ),
            )
        }

        val signature =
            "%PDF-".encodeToByteArray()

        val looksLikePdf =
            bytes.size >=
                    signature.size &&
                    signature.indices.all {
                        bytes[it] ==
                                signature[it]
                    }

        if (!looksLikePdf) {
            throw ValidationException(
                message =
                    "The uploaded file is not a valid PDF.",
                details =
                    mapOf(
                        "file" to
                                "invalid_pdf_signature",
                    ),
            )
        }

        return fileName
            .take(255)
    }

    private fun buildStorageKey(
        companyId: UUID,
        clientId: UUID,
        locationId: UUID,
        postOrderId: UUID,
        versionId: UUID,
    ): String =
        listOf(
            companyId,
            clientId,
            locationId,
            postOrderId,
            "$versionId.pdf",
        )
            .joinToString("/")
}
