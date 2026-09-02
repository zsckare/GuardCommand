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

    /*
     * Execution requirements.
     *
     * Requisitos que deberá cumplir el guardia para completar la Task.
     */
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,

    val status: ShiftTaskStatus,
    val completedAt: Instant?,
    val completedByEmployeeId: UUID?,

    /*
     * Completion metadata.
     *
     * Metadatos capturados al completar la Task.
     */
    val completionNote: String? = null,
    val completionLatitude: Double? = null,
    val completionLongitude: Double? = null,

    val createdByEmployeeId: UUID,
    val updatedByEmployeeId: UUID,
    val createdAt: Instant,
    val updatedAt: Instant,
)