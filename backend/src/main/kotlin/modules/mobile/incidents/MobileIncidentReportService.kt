package com.modules.mobile.incidents

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.incidents.IncidentAttachment
import com.modules.incidents.IncidentAttachmentType
import com.modules.incidents.IncidentReportFileStorage
import com.modules.incidents.IncidentReportRepository
import com.modules.incidents.IncidentReportStatus
import com.modules.incidents.IncidentSeverity
import com.modules.incidents.IncidentType
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftRepository
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * Employee Incident Report use cases.
 *
 * Security/lifecycle rules:
 * - companyId + employeeId always come from JWT.
 * - every operation verifies Shift ownership.
 * - creating/editing/submitting a report requires an active Clock In.
 * - only DRAFT reports can be edited or receive/delete attachments.
 * - SUBMITTED reports are immutable evidence.
 * - reads remain available after Clock Out.
 */
class MobileIncidentReportService(
    private val shiftRepository:
    ShiftRepository,
    private val repository:
    IncidentReportRepository,
    private val fileStorage:
    IncidentReportFileStorage,
) {

    companion object {
        const val MAX_ATTACHMENTS_PER_REPORT = 15
        const val MAX_PHOTO_BYTES: Long =
            10L * 1024L * 1024L
        const val MAX_FILE_BYTES: Long =
            25L * 1024L * 1024L

        const val MAX_LOCATION_LENGTH = 500
        const val MAX_PERSONS_LENGTH = 4000
        const val MAX_DESCRIPTION_LENGTH = 12000
        const val MAX_ACTION_LENGTH = 8000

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
    ): List<MobileIncidentReportResponse> {
        requireOwnedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        return repository
            .findByShift(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
            )
            .map {
                it.toMobileResponse()
            }
    }

    suspend fun createDraft(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        request: MobileIncidentReportRequest,
    ): MobileIncidentReportResponse {
        requireWritableShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        val input =
            validateRequest(request)

        val reportId =
            parseClientGeneratedId(
                request.clientGeneratedId,
                fieldName = "clientGeneratedId",
            ) ?: UUID.randomUUID()

        return repository
            .createDraft(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                incidentType = input.incidentType,
                severity = input.severity,
                occurredAt = input.occurredAt,
                locationDetails =
                    input.locationDetails,
                personsInvolved =
                    input.personsInvolved,
                description =
                    input.description,
                actionTaken =
                    input.actionTaken,
                reportId =
                    reportId,
            )
            ?.toMobileResponse()
            ?: throw ConflictException(
                code =
                    "INCIDENT_CLIENT_ID_CONFLICT",
                message =
                    "This Incident Report clientGeneratedId is already used by another resource.",
            )
    }

    suspend fun updateDraft(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        reportId: UUID,
        request: MobileIncidentReportRequest,
    ): MobileIncidentReportResponse {
        requireWritableShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        requireDraft(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
            reportId = reportId,
        )

        val input =
            validateRequest(request)

        return repository
            .updateDraft(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
                incidentType = input.incidentType,
                severity = input.severity,
                occurredAt = input.occurredAt,
                locationDetails =
                    input.locationDetails,
                personsInvolved =
                    input.personsInvolved,
                description =
                    input.description,
                actionTaken =
                    input.actionTaken,
            )
            ?.toMobileResponse()
            ?: throw NotFoundException(
                code =
                    "INCIDENT_REPORT_NOT_FOUND",
                message =
                    "The Incident Report does not exist.",
            )
    }

    suspend fun submit(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        reportId: UUID,
    ): MobileIncidentReportResponse {
        requireWritableShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        requireDraft(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
            reportId = reportId,
        )

        return repository
            .submitDraft(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
            )
            ?.toMobileResponse()
            ?: throw ConflictException(
                code =
                    "INCIDENT_ALREADY_SUBMITTED",
                message =
                    "This Incident Report has already been submitted.",
            )
    }

    suspend fun addAttachment(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        reportId: UUID,
        clientGeneratedId: String?,
        originalFileName: String,
        contentType: String?,
        bytes: ByteArray,
    ): MobileIncidentAttachmentResponse {
        requireWritableShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        requireDraft(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
            reportId = reportId,
        )

        /*
         * A stable client UUID makes multipart replay idempotent. If the server
         * committed the first upload but the response was lost, the retry
         * returns that same evidence row instead of storing a duplicate.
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
                existingAttachment.incidentReportId !=
                reportId
            ) {
                throw ConflictException(
                    code =
                        "INCIDENT_ATTACHMENT_CLIENT_ID_CONFLICT",
                    message =
                        "This attachment ID is already in use.",
                )
            }

            return existingAttachment
                .toMobileResponse()
        }

        if (
            repository.countAttachments(
                companyId = companyId,
                shiftId = shiftId,
                reportId = reportId,
            ) >= MAX_ATTACHMENTS_PER_REPORT
        ) {
            throw ValidationException(
                message =
                    "An Incident Report can contain at most $MAX_ATTACHMENTS_PER_REPORT attachments.",
            )
        }

        val normalizedType =
            contentType
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                ?: ""

        if (normalizedType !in FILE_TYPES) {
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
                IncidentAttachmentType.PHOTO
            } else {
                IncidentAttachmentType.FILE
            }

        val maximumBytes =
            if (
                attachmentType ==
                IncidentAttachmentType.PHOTO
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

        validateSignature(
            mimeType = normalizedType,
            bytes = bytes,
        )

        val safeOriginalName =
            normalizeFileName(
                originalFileName,
            )

        val storageKey =
            "$companyId/$shiftId/$reportId/$attachmentId${extensionFor(normalizedType)}"

        fileStorage.save(
            storageKey = storageKey,
            bytes = bytes,
        )

        return repository
            .addAttachment(
                attachmentId =
                    attachmentId,
                companyId =
                    companyId,
                shiftId =
                    shiftId,
                reportId =
                    reportId,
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
        reportId: UUID,
        attachmentId: UUID,
    ): Pair<IncidentAttachment, ByteArray> {
        requireOwnedShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        val attachment =
            repository.findAttachment(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
                attachmentId =
                    attachmentId,
            )
                ?: throw NotFoundException(
                    code =
                        "INCIDENT_ATTACHMENT_NOT_FOUND",
                    message =
                        "The Incident Report attachment does not exist.",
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
        reportId: UUID,
        attachmentId: UUID,
    ) {
        requireWritableShift(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
        )

        requireDraft(
            companyId = companyId,
            employeeId = employeeId,
            shiftId = shiftId,
            reportId = reportId,
        )

        val attachment =
            repository.findAttachment(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
                attachmentId =
                    attachmentId,
            )
                ?: throw NotFoundException(
                    code =
                        "INCIDENT_ATTACHMENT_NOT_FOUND",
                    message =
                        "The Incident Report attachment does not exist.",
                )

        val deleted =
            repository.deleteAttachment(
                companyId = companyId,
                shiftId = shiftId,
                reportId = reportId,
                attachmentId =
                    attachmentId,
            )

        if (deleted) {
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
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )
            ?: throw NotFoundException(
                code = "SHIFT_NOT_FOUND",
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
                companyId = companyId,
                employeeId = employeeId,
                shiftId = shiftId,
            )

        if (
            shift.lifecycleStatus.name !=
            "IN_PROGRESS" ||
            shift.employeeClockInUtc == null ||
            shift.employeeClockOutUtc != null
        ) {
            throw ConflictException(
                code =
                    "INCIDENT_REPORTS_READ_ONLY",
                message =
                    "Incident Reports can be modified only while you are clocked in.",
            )
        }

        return shift
    }

    private suspend fun requireDraft(
        companyId: UUID,
        employeeId: UUID,
        shiftId: UUID,
        reportId: UUID,
    ) {
        val report =
            repository.findReport(
                companyId = companyId,
                shiftId = shiftId,
                employeeId = employeeId,
                reportId = reportId,
            )
                ?: throw NotFoundException(
                    code =
                        "INCIDENT_REPORT_NOT_FOUND",
                    message =
                        "The Incident Report does not exist.",
                )

        if (
            report.report.status !=
            IncidentReportStatus.DRAFT
        ) {
            throw ConflictException(
                code =
                    "INCIDENT_REPORT_SUBMITTED",
                message =
                    "Submitted Incident Reports cannot be modified.",
            )
        }
    }

    /**
     * Optional for backwards compatibility. Offline-capable clients provide a
     * stable UUID before enqueueing the create operation.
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

    private fun validateRequest(
        request: MobileIncidentReportRequest,
    ): ValidatedReport {
        val incidentType =
            try {
                IncidentType.valueOf(
                    request.incidentType
                        .trim()
                        .uppercase(),
                )
            } catch (
                _: IllegalArgumentException
            ) {
                throw ValidationException(
                    message =
                        "Invalid Incident Report type.",
                )
            }

        val severity =
            try {
                IncidentSeverity.valueOf(
                    request.severity
                        .trim()
                        .uppercase(),
                )
            } catch (
                _: IllegalArgumentException
            ) {
                throw ValidationException(
                    message =
                        "Invalid Incident Report severity.",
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

        val description =
            request.description.trim()

        if (description.isEmpty()) {
            throw ValidationException(
                message =
                    "Incident description is required.",
            )
        }

        if (
            description.length >
            MAX_DESCRIPTION_LENGTH
        ) {
            throw ValidationException(
                message =
                    "Incident description cannot exceed $MAX_DESCRIPTION_LENGTH characters.",
            )
        }

        val locationDetails =
            normalizeOptional(
                request.locationDetails,
                MAX_LOCATION_LENGTH,
                "Location details",
            )

        val personsInvolved =
            normalizeOptional(
                request.personsInvolved,
                MAX_PERSONS_LENGTH,
                "Persons involved",
            )

        val actionTaken =
            normalizeOptional(
                request.actionTaken,
                MAX_ACTION_LENGTH,
                "Action taken",
            )

        return ValidatedReport(
            incidentType = incidentType,
            severity = severity,
            occurredAt = occurredAt,
            locationDetails =
                locationDetails,
            personsInvolved =
                personsInvolved,
            description = description,
            actionTaken =
                actionTaken,
        )
    }

    private fun normalizeOptional(
        value: String?,
        maximumLength: Int,
        fieldName: String,
    ): String? {
        val normalized =
            value?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }

        if (
            normalized != null &&
            normalized.length >
            maximumLength
        ) {
            throw ValidationException(
                message =
                    "$fieldName cannot exceed $maximumLength characters.",
            )
        }

        return normalized
    }

    private fun normalizeFileName(
        value: String,
    ): String {
        val normalized =
            value.substringAfterLast('/')
                .substringAfterLast('\\')
                .trim()

        if (normalized.isEmpty()) {
            throw ValidationException(
                message =
                    "The attachment file name is invalid.",
            )
        }

        return normalized.take(255)
    }

    private fun validateSignature(
        mimeType: String,
        bytes: ByteArray,
    ) {
        val valid =
            when (mimeType) {
                "application/pdf" ->
                    bytes.size >= 5 &&
                            bytes
                                .copyOfRange(0, 5)
                                .toString(
                                    Charsets.US_ASCII
                                ) == "%PDF-"

                "image/jpeg" ->
                    bytes.size >= 3 &&
                            bytes[0] ==
                            0xFF.toByte() &&
                            bytes[1] ==
                            0xD8.toByte() &&
                            bytes[2] ==
                            0xFF.toByte()

                "image/png" ->
                    bytes.size >= 8 &&
                            bytes[0] ==
                            0x89.toByte() &&
                            bytes[1] ==
                            0x50.toByte() &&
                            bytes[2] ==
                            0x4E.toByte() &&
                            bytes[3] ==
                            0x47.toByte()

                "image/webp" ->
                    bytes.size >= 12 &&
                            bytes
                                .copyOfRange(0, 4)
                                .toString(
                                    Charsets.US_ASCII
                                ) == "RIFF" &&
                            bytes
                                .copyOfRange(8, 12)
                                .toString(
                                    Charsets.US_ASCII
                                ) == "WEBP"

                else -> false
            }

        if (!valid) {
            throw ValidationException(
                message =
                    "The attachment contents do not match its file type.",
            )
        }
    }

    private fun extensionFor(
        mimeType: String,
    ): String =
        when (mimeType) {
            "image/jpeg" -> ".jpg"
            "image/png" -> ".png"
            "image/webp" -> ".webp"
            "application/pdf" -> ".pdf"
            else -> ""
        }

    private data class ValidatedReport(
        val incidentType: IncidentType,
        val severity: IncidentSeverity,
        val occurredAt: Instant,
        val locationDetails: String?,
        val personsInvolved: String?,
        val description: String,
        val actionTaken: String?,
    )
}
