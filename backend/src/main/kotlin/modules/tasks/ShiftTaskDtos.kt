package com.modules.tasks

import kotlinx.serialization.Serializable

@Serializable
data class ShiftTaskUpsertRequest(
    val title: String,
    val instructions: String? = null,
    val sortOrder: Int = 0,
    val dueAt: String? = null,
    val required: Boolean = true,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
)

/**
 * Mobile execution payload for completing a Shift Task.
 *
 * Payload de ejecución Mobile para completar una Shift Task.
 */
@Serializable
data class ShiftTaskCompletionRequest(
    val note: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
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

    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,

    val status: String,
    val completedAt: String?,
    val completedByEmployeeId: String?,

    val completionNote: String? = null,
    val completionLatitude: Double? = null,
    val completionLongitude: Double? = null,

    val createdAt: String,
    val updatedAt: String,
)

fun ShiftTask.toResponse() =
    ShiftTaskResponse(
        id =
            id.toString(),
        shiftId =
            shiftId.toString(),
        sourceTaskCatalogId =
            sourceTaskCatalogId
                ?.toString(),
        sourceTaskGroupId =
            sourceTaskGroupId
                ?.toString(),
        title =
            title,
        instructions =
            instructions,
        sortOrder =
            sortOrder,
        dueAt =
            dueAt?.toString(),
        required =
            required,
        requireNote =
            requireNote,
        requirePhoto =
            requirePhoto,
        requireGps =
            requireGps,
        status =
            status.name,
        completedAt =
            completedAt?.toString(),
        completedByEmployeeId =
            completedByEmployeeId
                ?.toString(),
        completionNote =
            completionNote,
        completionLatitude =
            completionLatitude,
        completionLongitude =
            completionLongitude,
        createdAt =
            createdAt.toString(),
        updatedAt =
            updatedAt.toString(),
    )