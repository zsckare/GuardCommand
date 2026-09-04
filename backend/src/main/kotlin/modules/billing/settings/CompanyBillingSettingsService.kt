package com.modules.billing.settings

import com.common.NotFoundException
import com.common.ValidationException
import java.util.UUID

class CompanyBillingSettingsService(
    private val repository: CompanyBillingSettingsRepository =
        CompanyBillingSettingsRepository(),
    private val logoFileStorage: CompanyBillingLogoFileStorage,
) {
    companion object {
        const val MAX_LOGO_BYTES: Long = 5L * 1024L * 1024L
    }

    suspend fun get(companyId: UUID): CompanyBillingSettingsResponse =
        repository.getOrCreate(companyId).toResponse()

    suspend fun update(
        companyId: UUID,
        request: UpdateCompanyBillingSettingsRequest,
    ): CompanyBillingSettingsResponse {
        val prefix = request.invoicePrefix.trim().uppercase()
        if (!prefix.matches(Regex("[A-Z0-9_-]{1,20}"))) {
            throw ValidationException(
                message = "Invoice prefix may only contain letters, numbers, underscore or dash.",
                details = mapOf("invoicePrefix" to "invalid_format"),
            )
        }

        if (request.defaultDueDays !in 0..365) {
            throw ValidationException(
                message = "Default due days must be between 0 and 365.",
                details = mapOf("defaultDueDays" to "out_of_range"),
            )
        }

        request.billingEmail
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { email ->
                if (!email.contains('@')) {
                    throw ValidationException(
                        message = "Billing email is invalid.",
                        details = mapOf("billingEmail" to "invalid_format"),
                    )
                }
            }

        return repository.update(
            companyId = companyId,
            request = request.copy(invoicePrefix = prefix),
        ).toResponse()
    }

    suspend fun uploadLogo(
        companyId: UUID,
        originalFileName: String?,
        contentType: String?,
        bytes: ByteArray,
    ): CompanyBillingSettingsResponse {
        val detected = detectLogoType(bytes)
        val declared = contentType?.substringBefore(';')?.trim()?.lowercase()

        if (bytes.isEmpty()) {
            throw ValidationException(message = "Logo file is empty.")
        }
        if (bytes.size.toLong() > MAX_LOGO_BYTES) {
            throw ValidationException(message = "Logo must be 5 MB or smaller.")
        }
        if (detected == null) {
            throw ValidationException(
                message = "Logo must be a PNG, JPG/JPEG, or WebP image.",
            )
        }
        if (declared != null && declared !in detected.acceptedMimeTypes) {
            throw ValidationException(
                message = "The uploaded file content does not match its image type.",
            )
        }

        val normalizedFileName =
            originalFileName
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.take(255)
                ?: "company-logo.${detected.extension}"

        // Every upload gets a new immutable key. Old files are intentionally
        // retained because finalized/historical invoices may snapshot them.
        val storageKey =
            "${companyId}/logos/${UUID.randomUUID()}.${detected.extension}"

        logoFileStorage.save(storageKey, bytes)

        return repository.updateLogo(
            companyId = companyId,
            storageKey = storageKey,
            fileName = normalizedFileName,
            mimeType = detected.mimeType,
            fileSizeBytes = bytes.size.toLong(),
        ).toResponse()
    }

    suspend fun readLogo(companyId: UUID): CompanyBillingLogoDocument {
        val settings = repository.getOrCreate(companyId)
        val storageKey = settings.logoStorageKey
            ?: throw NotFoundException(
                code = "BILLING_LOGO_NOT_FOUND",
                message = "Company Billing logo has not been configured.",
            )

        return CompanyBillingLogoDocument(
            fileName = settings.logoFileName ?: "company-logo",
            mimeType = settings.logoMimeType ?: "application/octet-stream",
            bytes = logoFileStorage.read(storageKey),
        )
    }

    suspend fun removeLogo(companyId: UUID): CompanyBillingSettingsResponse =
        repository.clearLogo(companyId).toResponse()

    private fun detectLogoType(bytes: ByteArray): DetectedLogoType? {
        if (bytes.size >= 8 &&
            bytes[0].toInt() and 0xFF == 0x89 &&
            bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() && bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() && bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        ) {
            return DetectedLogoType(
                mimeType = "image/png",
                extension = "png",
                acceptedMimeTypes = setOf("image/png"),
            )
        }

        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return DetectedLogoType(
                mimeType = "image/jpeg",
                extension = "jpg",
                acceptedMimeTypes = setOf("image/jpeg", "image/jpg"),
            )
        }

        if (bytes.size >= 12 &&
            String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
            String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP"
        ) {
            return DetectedLogoType(
                mimeType = "image/webp",
                extension = "webp",
                acceptedMimeTypes = setOf("image/webp"),
            )
        }

        return null
    }
}

private data class DetectedLogoType(
    val mimeType: String,
    val extension: String,
    val acceptedMimeTypes: Set<String>,
)
