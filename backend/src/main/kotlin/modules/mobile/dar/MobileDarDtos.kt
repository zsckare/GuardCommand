package com.modules.mobile.dar

import com.modules.dar.DarAttachment
import com.modules.dar.DarEntryWithAttachments
import kotlinx.serialization.Serializable

@Serializable
data class MobileDarEntryRequest(
    /**
     * Optional client-generated UUID used only when creating an entry.
     *
     * Offline GuardCommand Mobile generates this before enqueueing the POST.
     * Replaying the same POST therefore targets the same database identity
     * instead of creating a duplicate DAR row.
     */
    val clientGeneratedId: String? = null,
    val activityType: String,
    val priority: String = "NORMAL",
    val occurredAt: String,
    val notes: String,
)

@Serializable
data class MobileDarAttachmentResponse(
    val id: String,
    val attachmentType: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: String,
)

@Serializable
data class MobileDarEntryResponse(
    val id: String,
    val activityType: String,
    val priority: String,
    val occurredAt: String,
    val notes: String,
    val createdAt: String,
    val updatedAt: String,
    val attachments:
    List<MobileDarAttachmentResponse>,
)

fun DarEntryWithAttachments.toMobileResponse() =
    MobileDarEntryResponse(
        id =
            entry.id.toString(),
        activityType =
            entry.activityType.name,
        priority =
            entry.priority.name,
        occurredAt =
            entry.occurredAt.toString(),
        notes =
            entry.notes,
        createdAt =
            entry.createdAt.toString(),
        updatedAt =
            entry.updatedAt.toString(),
        attachments =
            attachments.map {
                it.toMobileResponse()
            },
    )

fun DarAttachment.toMobileResponse() =
    MobileDarAttachmentResponse(
        id =
            id.toString(),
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
