package com.modules.mobile.dar

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.dar.DarActivityType
import com.modules.dar.DarAttachment
import com.modules.dar.DarAttachmentType
import com.modules.dar.DarFileStorage
import com.modules.dar.DarPriority
import com.modules.dar.DarRepository
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftRepository
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Employee DAR use cases.
 *
 * Security boundary:
 * - companyId and employeeId always come from JWT.
 * - shift ownership is verified on every operation.
 * - writes are allowed only while the employee is actively clocked in.
 * - reads remain possible after Clock Out so completed DAR history is preserved.
 */
class MobileDarService(
    private val shiftRepository:
    ShiftRepository,
    private val repository:
    DarRepository,
    private val fileStorage:
    DarFileStorage,
) {

    companion object {
        const val MAX_ATTACHMENTS_PER_ENTRY =
            10

        const val MAX_PHOTO_BYTES:
                Long =
            10L * 1024L * 1024L

        const val MAX_FILE_BYTES:
                Long =
            25L * 1024L * 1024L

        const val MAX_NOTES_LENGTH =
            4000

        private val PHOTO_TYPES =
            setOf(
                "image/jpeg",
                "image/png",
                "image/webp",
            )

        private val FILE_TYPES =
            PHOTO_TYPES +
                    "application/pdf"
    }

    suspend fun findForShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): List<MobileDarEntryResponse> {
        requireOwnedShift(
            companyId =
                companyId,
            employeeId =
                employeeId,
            shiftId =
                shiftId,
        )

        return repository
            .findByShift(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                employeeId =
                    employeeId,
            )
            .map {
                it.toMobileResponse()
            }
    }

    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        request: MobileDarEntryRequest,
    ): MobileDarEntryResponse {
        requireWritableShift(
            companyId =
                companyId,
            employeeId =
                employeeId,
            shiftId =
                shiftId,
        )

        val input =
            validateEntryRequest(
                request,
            )

        val entryId =
            parseClientGeneratedId(
                request.clientGeneratedId,
                fieldName = "clientGeneratedId",
            ) ?: UUID.randomUUID()

        return repository
            .create(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                employeeId =
                    employeeId,
                activityType =
                    input.activityType,
                priority =
                    input.priority,
                occurredAt =
                    input.occurredAt,
                notes =
                    input.notes,
                entryId =
                    entryId,
            )
            ?.toMobileResponse()
            ?: throw ConflictException(
                code =
                    "DAR_CLIENT_ID_CONFLICT",
                message =
                    "This DAR clientGeneratedId is already used by another resource.",
            )
    }

    suspend fun update(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        entryId: UUID,
        request: MobileDarEntryRequest,
    ): MobileDarEntryResponse {
        requireWritableShift(
            companyId =
                companyId,
            employeeId =
                employeeId,
            shiftId =
                shiftId,
        )

        val input =
            validateEntryRequest(
                request,
            )

        return repository
            .update(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                employeeId =
                    employeeId,
                entryId =
                    entryId,
                activityType =
                    input.activityType,
                priority =
                    input.priority,
                occurredAt =
                    input.occurredAt,
                notes =
                    input.notes,
            )
            ?.toMobileResponse()
            ?: throw NotFoundException(
                code =
                    "DAR_ENTRY_NOT_FOUND",
                message =
                    "The DAR entry does not exist.",
            )
    }

    suspend fun addAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        entryId: UUID,
        clientGeneratedId: String?,
        originalFileName: String,
        contentType: String?,
        bytes: ByteArray,
    ): MobileDarAttachmentResponse {
        requireWritableShift(
            companyId =
                companyId,
            employeeId =
                employeeId,
            shiftId =
                shiftId,
        )

        repository
            .findEntry(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                employeeId =
                    employeeId,
                entryId =
                    entryId,
            )
            ?: throw NotFoundException(
                code =
                    "DAR_ENTRY_NOT_FOUND",
                message =
                    "The DAR entry does not exist.",
            )

        /*
         * Offline uploads need a stable server identity for the same reason as
         * offline DAR creates: the server may commit the upload while the client
         * loses the response. Replaying the same multipart request must return
         * the same attachment instead of creating duplicate evidence.
         */
        val attachmentId =
            clientGeneratedId
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.let {
                    try {
                        UUID.fromString(it)
                    } catch (
                        _: IllegalArgumentException
                    ) {
                        throw ValidationException(
                            message =
                                "Invalid clientGeneratedId.",
                        )
                    }
                }
                ?: UUID.randomUUID()

        val existingAttachment =
            repository.findAttachmentById(
                attachmentId
            )

        if (existingAttachment != null) {
            if (
                existingAttachment.companyId !=
                companyId ||
                existingAttachment.shiftId !=
                shiftId ||
                existingAttachment.darEntryId !=
                entryId
            ) {
                throw ConflictException(
                    code =
                        "DAR_ATTACHMENT_CLIENT_ID_CONFLICT",
                    message =
                        "This attachment ID is already in use.",
                )
            }

            return existingAttachment
                .toMobileResponse()
        }

        if (
            repository.countAttachments(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                entryId =
                    entryId,
            ) >=
            MAX_ATTACHMENTS_PER_ENTRY
        ) {
            throw ValidationException(
                message =
                    "A DAR entry can contain at most $MAX_ATTACHMENTS_PER_ENTRY attachments.",
            )
        }

        val normalizedType =
            contentType
                ?.substringBefore(
                    ';',
                )
                ?.trim()
                ?.lowercase()
                ?: ""

        if (
            normalizedType !in
            FILE_TYPES
        ) {
            throw ValidationException(
                message =
                    "Only JPEG, PNG, WebP and PDF files are supported.",
            )
        }

        if (bytes.isEmpty()) {
            throw ValidationException(
                message =
                    "The attachment is empty.",
            )
        }

        val attachmentType =
            if (
                normalizedType in
                PHOTO_TYPES
            ) {
                DarAttachmentType.PHOTO
            } else {
                DarAttachmentType.FILE
            }

        val maximumBytes =
            if (
                attachmentType ==
                DarAttachmentType.PHOTO
            ) {
                MAX_PHOTO_BYTES
            } else {
                MAX_FILE_BYTES
            }

        if (
            bytes.size.toLong() >
            maximumBytes
        ) {
            val maxMb =
                maximumBytes /
                        1024L /
                        1024L

            throw ValidationException(
                message =
                    "This attachment cannot exceed $maxMb MB.",
            )
        }

        val safeOriginalName =
            normalizeFileName(
                originalFileName,
            )

        validateSignature(
            mimeType =
                normalizedType,
            bytes =
                bytes,
        )

        val extension =
            extensionFor(
                normalizedType,
            )

        val storageKey =
            "$companyId/$shiftId/$entryId/$attachmentId$extension"

        /*
         * Save first so the DB never references a file that failed to persist.
         * A DB failure after this point can leave an orphan; future storage
         * cleanup can safely remove unreferenced objects.
         */
        fileStorage.save(
            storageKey =
                storageKey,
            bytes =
                bytes,
        )

        return repository
            .addAttachment(
                attachmentId =
                    attachmentId,
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                entryId =
                    entryId,
                attachmentType =
                    attachmentType,
                originalFileName =
                    safeOriginalName,
                storageKey =
                    storageKey,
                mimeType =
                    normalizedType,
                fileSizeBytes =
                    bytes.size.toLong(),
            )
            .toMobileResponse()
    }

    suspend fun readAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        entryId: UUID,
        attachmentId: UUID,
    ): Pair<DarAttachment, ByteArray> {
        requireOwnedShift(
            companyId =
                companyId,
            employeeId =
                employeeId,
            shiftId =
                shiftId,
        )

        val attachment =
            repository.findAttachment(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                employeeId =
                    employeeId,
                entryId =
                    entryId,
                attachmentId =
                    attachmentId,
            )
                ?: throw NotFoundException(
                    code =
                        "DAR_ATTACHMENT_NOT_FOUND",
                    message =
                        "The DAR attachment does not exist.",
                )

        return attachment to
                fileStorage.read(
                    attachment.storageKey
                )
    }

    suspend fun deleteAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        entryId: UUID,
        attachmentId: UUID,
    ) {
        requireWritableShift(
            companyId =
                companyId,
            employeeId =
                employeeId,
            shiftId =
                shiftId,
        )

        val attachment =
            repository.findAttachment(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                employeeId =
                    employeeId,
                entryId =
                    entryId,
                attachmentId =
                    attachmentId,
            )
                ?: throw NotFoundException(
                    code =
                        "DAR_ATTACHMENT_NOT_FOUND",
                    message =
                        "The DAR attachment does not exist.",
                )

        val deleted =
            repository.deleteAttachment(
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                entryId =
                    entryId,
                attachmentId =
                    attachmentId,
            )

        if (deleted) {
            /*
             * DB deletion comes first. If local storage deletion fails, the
             * evidence is no longer reachable through the app and can be
             * cleaned as an orphan later.
             */
            fileStorage.delete(
                attachment.storageKey
            )
        }
    }

    private suspend fun requireOwnedShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift =
        shiftRepository
            .findPublishedByIdAndEmployee(
                companyId =
                    companyId,
                employeeId =
                    employeeId,
                shiftId =
                    shiftId,
            )
            ?: throw NotFoundException(
                code =
                    "SHIFT_NOT_FOUND",
                message =
                    "The requested shift does not exist.",
            )

    private suspend fun requireWritableShift(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
    ): Shift {
        val shift =
            requireOwnedShift(
                companyId =
                    companyId,
                employeeId =
                    employeeId,
                shiftId =
                    shiftId,
            )

        if (
            shift.lifecycleStatus.name !=
            "IN_PROGRESS" ||
            shift.employeeClockInUtc == null ||
            shift.employeeClockOutUtc !=
            null
        ) {
            throw ConflictException(
                code =
                    "DAR_READ_ONLY",
                message =
                    "DAR can be modified only while you are clocked in.",
            )
        }

        return shift
    }

    /**
     * Client-generated IDs make offline POST retries idempotent while keeping
     * older clients backwards compatible when the field is absent.
     */
    private fun parseClientGeneratedId(
        value: String?,
        fieldName: String,
    ): UUID? {
        val normalized =
            value?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return null

        return try {
            UUID.fromString(normalized)
        } catch (_: IllegalArgumentException) {
            throw ValidationException(
                message =
                    "$fieldName must be a valid UUID.",
            )
        }
    }

    private fun validateEntryRequest(
        request: MobileDarEntryRequest,
    ): ValidatedEntry {
        val activityType =
            try {
                DarActivityType.valueOf(
                    request.activityType
                        .trim()
                        .uppercase(),
                )
            } catch (
                _: IllegalArgumentException
            ) {
                throw ValidationException(
                    message =
                        "Invalid DAR activity type.",
                )
            }

        val priority =
            try {
                DarPriority.valueOf(
                    request.priority
                        .trim()
                        .uppercase(),
                )
            } catch (
                _: IllegalArgumentException
            ) {
                throw ValidationException(
                    message =
                        "Invalid DAR priority.",
                )
            }

        val occurredAt =
            try {
                Instant.parse(
                    request.occurredAt
                        .trim()
                )
            } catch (
                _: DateTimeParseException
            ) {
                throw ValidationException(
                    message =
                        "Invalid occurredAt timestamp.",
                )
            }

        val notes =
            request.notes.trim()

        if (notes.isEmpty()) {
            throw ValidationException(
                message =
                    "DAR notes are required.",
            )
        }

        if (
            notes.length >
            MAX_NOTES_LENGTH
        ) {
            throw ValidationException(
                message =
                    "DAR notes cannot exceed $MAX_NOTES_LENGTH characters.",
            )
        }

        return ValidatedEntry(
            activityType =
                activityType,
            priority =
                priority,
            occurredAt =
                occurredAt,
            notes =
                notes,
        )
    }

    private fun normalizeFileName(
        value: String,
    ): String {
        val normalized =
            value
                .trim()
                .replace(
                    "\r",
                    "",
                )
                .replace(
                    "\n",
                    "",
                )
                .replace(
                    "\"",
                    "",
                )
                .take(
                    255,
                )

        if (normalized.isEmpty()) {
            throw ValidationException(
                message =
                    "Attachment file name is required.",
            )
        }

        return normalized
    }

    private fun validateSignature(
        mimeType: String,
        bytes: ByteArray,
    ) {
        if (
            mimeType ==
            "application/pdf"
        ) {
            val signature =
                bytes
                    .take(
                        5,
                    )
                    .toByteArray()
                    .toString(
                        Charsets.US_ASCII,
                    )

            if (
                signature !=
                "%PDF-"
            ) {
                throw ValidationException(
                    message =
                        "The selected PDF is not valid.",
                )
            }
        }
    }

    private fun extensionFor(
        mimeType: String,
    ): String =
        when (
            mimeType
        ) {
            "image/jpeg" ->
                ".jpg"

            "image/png" ->
                ".png"

            "image/webp" ->
                ".webp"

            "application/pdf" ->
                ".pdf"

            else ->
                ""
        }

    private data class ValidatedEntry(
        val activityType:
        DarActivityType,
        val priority:
        DarPriority,
        val occurredAt:
        Instant,
        val notes:
        String,
    )
}
