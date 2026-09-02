package com.modules.clienttasks

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

enum class ClientTaskCatalogStatus {
    ACTIVE,
    ARCHIVED,
}

data class ClientTaskCatalogItem(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val name: String,
    val instructions: String?,

    /*
     * Execution requirements inherited by future Shift Task snapshots.
     *
     * Requisitos de ejecución heredados por futuros snapshots de Shift Tasks.
     */
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,

    val status: ClientTaskCatalogStatus,
    val createdByEmployeeId: UUID,
    val updatedByEmployeeId: UUID,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Serializable
data class CreateClientTaskCatalogRequest(
    val name: String,
    val instructions: String? = null,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
)

@Serializable
data class UpdateClientTaskCatalogRequest(
    val name: String,
    val instructions: String? = null,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
    val status: String,
)

@Serializable
data class ClientTaskCatalogResponse(
    val id: String,
    val clientId: String,
    val name: String,
    val instructions: String?,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
)

fun ClientTaskCatalogItem.toResponse() =
    ClientTaskCatalogResponse(
        id = id.toString(),
        clientId = clientId.toString(),
        name = name,
        instructions = instructions,
        requireNote = requireNote,
        requirePhoto = requirePhoto,
        requireGps = requireGps,
        status = status.name,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
    )