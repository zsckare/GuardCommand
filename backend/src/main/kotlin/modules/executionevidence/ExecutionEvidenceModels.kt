package com.modules.executionevidence

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

/**
 * Photo evidence attached to one operational Shift Task.
 *
 * Evidencia fotográfica adjunta a una Shift Task operacional.
 */
data class ShiftTaskAttachment(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val shiftTaskId: UUID,
    val originalFileName: String,
    val storageKey: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdByEmployeeId: UUID,
    val createdAt: Instant,
)

/**
 * Photo evidence attached to one operational Patrol checkpoint.
 *
 * Evidencia fotográfica adjunta a un checkpoint operacional de Patrol.
 */
data class ShiftPatrolCheckpointAttachment(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val shiftPatrolId: UUID,
    val checkpointId: UUID,
    val originalFileName: String,
    val storageKey: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdByEmployeeId: UUID,
    val createdAt: Instant,
)

/**
 * HTTP response shared by Task and Patrol photo evidence endpoints.
 *
 * Respuesta HTTP compartida por endpoints de evidencia de Tasks y Patrols.
 */
@Serializable
data class ExecutionPhotoResponse(
    val id: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdByEmployeeId: String,
    val createdAt: String,
)

fun ShiftTaskAttachment.toResponse() =
    ExecutionPhotoResponse(
        id = id.toString(),
        originalFileName = originalFileName,
        mimeType = mimeType,
        fileSizeBytes = fileSizeBytes,
        createdByEmployeeId = createdByEmployeeId.toString(),
        createdAt = createdAt.toString(),
    )

fun ShiftPatrolCheckpointAttachment.toResponse() =
    ExecutionPhotoResponse(
        id = id.toString(),
        originalFileName = originalFileName,
        mimeType = mimeType,
        fileSizeBytes = fileSizeBytes,
        createdByEmployeeId = createdByEmployeeId.toString(),
        createdAt = createdAt.toString(),
    )
