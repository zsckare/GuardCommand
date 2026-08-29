package com.modules.tasks

import kotlinx.serialization.Serializable

@Serializable
data class ShiftTaskUpsertRequest(
    val title: String,
    val instructions: String? = null,
    val sortOrder: Int = 0,
    val dueAt: String? = null,
    val required: Boolean = true,
)

@Serializable
data class ShiftTaskResponse(
    val id: String,
    val shiftId: String,
    val sourceTaskCatalogId: String?,
    val sourceTaskGroupId: String?,
    val title: String,
    val instructions: String?,
    val sortOrder: Int,
    val dueAt: String?,
    val required: Boolean,
    val status: String,
    val completedAt: String?,
    val completedByEmployeeId: String?,
    val createdAt: String,
    val updatedAt: String,
)

fun ShiftTask.toResponse() =
    ShiftTaskResponse(
        id = id.toString(),
        shiftId = shiftId.toString(),
        sourceTaskCatalogId =
            sourceTaskCatalogId?.toString(),
        sourceTaskGroupId =
            sourceTaskGroupId?.toString(),
        title = title,
        instructions = instructions,
        sortOrder = sortOrder,
        dueAt = dueAt?.toString(),
        required = required,
        status = status.name,
        completedAt =
            completedAt?.toString(),
        completedByEmployeeId =
            completedByEmployeeId
                ?.toString(),
        createdAt =
            createdAt.toString(),
        updatedAt =
            updatedAt.toString(),
    )
