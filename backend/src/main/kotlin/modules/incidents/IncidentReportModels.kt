package com.modules.incidents

import java.time.Instant
import java.util.UUID

enum class IncidentType {
    SECURITY,
    THEFT,
    TRESPASS,
    MEDICAL,
    FIRE,
    PROPERTY_DAMAGE,
    SAFETY,
    DISTURBANCE,
    ACCESS_CONTROL,
    OTHER,
}

enum class IncidentSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL,
}

enum class IncidentReportStatus {
    DRAFT,
    SUBMITTED,
}

enum class IncidentAttachmentType {
    PHOTO,
    FILE,
}

data class IncidentReport(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val employeeId: UUID,
    val incidentType: IncidentType,
    val severity: IncidentSeverity,
    val status: IncidentReportStatus,
    val occurredAt: Instant,
    val locationDetails: String?,
    val personsInvolved: String?,
    val description: String,
    val actionTaken: String?,
    val submittedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class IncidentAttachment(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val incidentReportId: UUID,
    val attachmentType: IncidentAttachmentType,
    val originalFileName: String,
    val storageKey: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: Instant,
)

data class IncidentReportWithAttachments(
    val report: IncidentReport,
    val attachments: List<IncidentAttachment>,
)
