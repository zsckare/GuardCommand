package com.modules.dar

import java.time.Instant
import java.util.UUID

enum class DarActivityType {
    GENERAL,
    PATROL,
    OBSERVATION,
    VISITOR,
    DELIVERY,
    ACCESS_CONTROL,
    OPENING,
    CLOSING,
    BREAK,
    OTHER,
}

enum class DarPriority {
    NORMAL,
    IMPORTANT,
}

enum class DarAttachmentType {
    PHOTO,
    FILE,
}

data class DarEntry(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val employeeId: UUID,
    val activityType: DarActivityType,
    val priority: DarPriority,
    val occurredAt: Instant,
    val notes: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class DarAttachment(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val darEntryId: UUID,
    val attachmentType: DarAttachmentType,
    val originalFileName: String,
    val storageKey: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: Instant,
)

data class DarEntryWithAttachments(
    val entry: DarEntry,
    val attachments: List<DarAttachment>,
)
