package com.modules.patrols

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

enum class ShiftPatrolStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
}

enum class ShiftPatrolCheckpointStatus {
    PENDING,
    COMPLETED,
    SKIPPED,
}

data class ShiftPatrol(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val sourcePatrolTemplateId: UUID,
    val name: String,
    val description: String?,
    val scheduledAt: Instant?,
    val status: ShiftPatrolStatus,
    val startedAt: Instant?,
    val completedAt: Instant?,
    val assignedByEmployeeId: UUID,
    val assignedAt: Instant,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/**
 * Stable operational checkpoint snapshot.
 *
 * Snapshot operacional estable de un checkpoint. Requirement fields are copied
 * from the reusable Template when the Patrol is assigned.
 */
data class ShiftPatrolCheckpoint(
    val id: UUID,
    val companyId: UUID,
    val shiftPatrolId: UUID,
    val sourceCheckpointId: UUID?,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
    val status: ShiftPatrolCheckpointStatus,
    val completedAt: Instant?,
    val completedByEmployeeId: UUID?,
    val completionNote: String? = null,
    val completionLatitude: Double? = null,
    val completionLongitude: Double? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class ShiftPatrolCheckpointSnapshotInput(
    val sourceCheckpointId: UUID?,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
)

@Serializable
data class AssignShiftPatrolRequest(
    val scheduledAt: String? = null,
)

/**
 * Completion payload shared by complete and skip checkpoint operations.
 *
 * Payload compartido por complete y skip. When status becomes SKIPPED,
 * `note` acts as the skip reason.
 */
@Serializable
data class ShiftPatrolCheckpointResolutionRequest(
    val note: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

@Serializable
data class ShiftPatrolCheckpointResponse(
    val id: String,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
    val status: String,
    val completedAt: String?,
    val completionNote: String? = null,
    val completionLatitude: Double? = null,
    val completionLongitude: Double? = null,
)

@Serializable
data class ShiftPatrolResponse(
    val id: String,
    val shiftId: String,
    val sourcePatrolTemplateId: String,
    val name: String,
    val description: String?,
    val scheduledAt: String?,
    val status: String,
    val startedAt: String?,
    val completedAt: String?,
    val checkpoints: List<ShiftPatrolCheckpointResponse>,
    val assignedAt: String,
)

@Serializable
data class ShiftPatrolOptionResponse(
    val templateId: String,
    val name: String,
    val description: String?,
    val templateStatus: String,
    val checkpointCount: Int,
    val recommended: Boolean,
    val assigned: Boolean,
    val assignedPatrol: ShiftPatrolResponse?,
)
