package com.modules.patrols

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

/**
 * Operational lifecycle of one Patrol assigned to one Shift.
 *
 * Execution will be driven by GuardCommand Mobile in the next layer.
 */
enum class ShiftPatrolStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
}

enum class ShiftPatrolCheckpointStatus {
    PENDING,
    COMPLETED,
}

/**
 * Stable operational snapshot of a Client Patrol Template.
 */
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
 * Stable checkpoint snapshot. The source ID is retained only as provenance;
 * the copied fields are what the guard actually executes.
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
    val status: ShiftPatrolCheckpointStatus,
    val completedAt: Instant?,
    val completedByEmployeeId: UUID?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class ShiftPatrolCheckpointSnapshotInput(
    val sourceCheckpointId: UUID?,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
)

@Serializable
data class AssignShiftPatrolRequest(
    /**
     * ISO-8601 UTC/offset timestamp, e.g. 2026-08-30T04:00:00Z.
     * Null means the Patrol has no specific due time inside the Shift.
     */
    val scheduledAt: String? = null,
)

@Serializable
data class ShiftPatrolCheckpointResponse(
    val id: String,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
    val status: String,
    val completedAt: String?,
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

/**
 * Admin option returned for Shift assignment UI.
 *
 * `recommended` is derived from the Template's Location/Site scope.
 * `assignedPatrol` is populated when this Template has already been
 * materialized on the Shift.
 */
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
