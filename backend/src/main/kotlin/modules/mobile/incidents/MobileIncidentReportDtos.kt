package com.modules.mobile.incidents

import com.modules.incidents.IncidentAttachment
import com.modules.incidents.IncidentReportWithAttachments
import kotlinx.serialization.Serializable

@Serializable
data class MobileIncidentReportRequest(
    /**
     * Optional client-generated UUID used only by createDraft.
     * Retries with the same value are idempotent.
     */
    val clientGeneratedId: String? = null,
    val incidentType: String,
    val severity: String,
    val occurredAt: String,
    val locationDetails: String? = null,
    val personsInvolved: String? = null,
    val description: String,
    val actionTaken: String? = null,
)

@Serializable
data class MobileIncidentAttachmentResponse(
    val id: String,
    val attachmentType: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: String,
)

@Serializable
data class MobileIncidentReportResponse(
    val id: String,
    val incidentType: String,
    val severity: String,
    val status: String,
    val occurredAt: String,
    val locationDetails: String?,
    val personsInvolved: String?,
    val description: String,
    val actionTaken: String?,
    val submittedAt: String?,
    val createdAt: String,
    val updatedAt: String,
    val attachments:
    List<MobileIncidentAttachmentResponse>,
)

fun IncidentReportWithAttachments.toMobileResponse() =
    MobileIncidentReportResponse(
        id = report.id.toString(),
        incidentType =
            report.incidentType.name,
        severity =
            report.severity.name,
        status =
            report.status.name,
        occurredAt =
            report.occurredAt.toString(),
        locationDetails =
            report.locationDetails,
        personsInvolved =
            report.personsInvolved,
        description =
            report.description,
        actionTaken =
            report.actionTaken,
        submittedAt =
            report.submittedAt
                ?.toString(),
        createdAt =
            report.createdAt.toString(),
        updatedAt =
            report.updatedAt.toString(),
        attachments =
            attachments.map {
                it.toMobileResponse()
            },
    )

fun IncidentAttachment.toMobileResponse() =
    MobileIncidentAttachmentResponse(
        id = id.toString(),
        attachmentType =
            attachmentType.name,
        originalFileName =
            originalFileName,
        mimeType =
            mimeType,
        fileSizeBytes =
            fileSizeBytes,
        createdAt =
            createdAt.toString(),
    )
