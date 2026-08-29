package com.modules.clienttasks

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

data class ShiftTaskGroupAssignment(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,
    val taskGroupId: UUID,
    val assignedByEmployeeId: UUID,
    val assignedAt: Instant,
)

data class ShiftTaskSnapshotInput(
    val sourceTaskCatalogId: UUID,
    val sourceTaskGroupId: UUID,
    val title: String,
    val instructions: String?,
    val sortOrder: Int,
    val dueAt: Instant?,
    val required: Boolean,
)

@Serializable
data class ShiftTaskGroupOptionResponse(
    val id: String,
    val name: String,
    val description: String?,
    val status: String,
    val taskCount: Int,
    val assigned: Boolean,
    val recommended: Boolean,
)
