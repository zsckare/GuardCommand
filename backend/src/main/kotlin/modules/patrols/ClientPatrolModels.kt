package com.modules.patrols

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

/** Lifecycle of a reusable Patrol Template definition. */
enum class ClientPatrolTemplateStatus {
    ACTIVE,
    ARCHIVED,
}

/** Reusable patrol definition owned by a Client. */
data class ClientPatrolTemplate(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val name: String,
    val description: String?,
    val status: ClientPatrolTemplateStatus,
    val createdByEmployeeId: UUID,
    val updatedByEmployeeId: UUID,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/**
 * One ordered checkpoint inside a Patrol Template.
 *
 * Un checkpoint ordenado dentro de un Patrol Template.
 */
data class ClientPatrolCheckpoint(
    val id: UUID,
    val companyId: UUID,
    val patrolTemplateId: UUID,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,

    /*
     * Execution requirements copied into the Shift Patrol snapshot.
     *
     * Requisitos de ejecución que se copiarán al snapshot del Shift Patrol.
     */
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,

    val createdAt: Instant,
)

/** Location/Site scope that makes a Patrol Template relevant to a Shift. */
data class ClientPatrolTemplateAssignment(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val patrolTemplateId: UUID,
    val locationId: UUID,
    val siteId: UUID?,
    val createdAt: Instant,
)

@Serializable
data class ClientPatrolCheckpointRequest(
    val name: String,
    val instructions: String? = null,
    val sortOrder: Int = 0,
    val required: Boolean = true,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
)

@Serializable
data class ClientPatrolTemplateAssignmentRequest(
    val locationId: String,
    val siteId: String? = null,
)

@Serializable
data class CreateClientPatrolTemplateRequest(
    val name: String,
    val description: String? = null,
    val checkpoints: List<ClientPatrolCheckpointRequest> = emptyList(),
    val assignments: List<ClientPatrolTemplateAssignmentRequest> = emptyList(),
)

@Serializable
data class UpdateClientPatrolTemplateRequest(
    val name: String,
    val description: String? = null,
    val status: String,
    val checkpoints: List<ClientPatrolCheckpointRequest> = emptyList(),
    val assignments: List<ClientPatrolTemplateAssignmentRequest> = emptyList(),
)

@Serializable
data class ClientPatrolCheckpointResponse(
    val id: String,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
    val requireNote: Boolean = false,
    val requirePhoto: Boolean = false,
    val requireGps: Boolean = false,
)

@Serializable
data class ClientPatrolTemplateAssignmentResponse(
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,
)

@Serializable
data class ClientPatrolTemplateResponse(
    val id: String,
    val clientId: String,
    val name: String,
    val description: String?,
    val status: String,
    val checkpoints: List<ClientPatrolCheckpointResponse>,
    val assignments: List<ClientPatrolTemplateAssignmentResponse>,
    val createdAt: String,
    val updatedAt: String,
)