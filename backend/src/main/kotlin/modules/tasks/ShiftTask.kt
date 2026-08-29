package com.modules.tasks

import java.time.Instant
import java.util.UUID

enum class ShiftTaskStatus {
    PENDING,
    COMPLETED,
}

data class ShiftTask(
    val id: UUID,
    val companyId: UUID,
    val shiftId: UUID,

    /*
     * Provenance is optional because an administrator may still add an
     * individual one-off task directly to a Shift.
     */
    val sourceTaskCatalogId: UUID?,
    val sourceTaskGroupId: UUID?,

    val title: String,
    val instructions: String?,
    val sortOrder: Int,
    val dueAt: Instant?,
    val required: Boolean,

    val status: ShiftTaskStatus,
    val completedAt: Instant?,
    val completedByEmployeeId: UUID?,

    val createdByEmployeeId: UUID,
    val updatedByEmployeeId: UUID,
    val createdAt: Instant,
    val updatedAt: Instant,
)
