package com.modules.clienttasks

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

enum class ClientTaskGroupStatus {
    ACTIVE,
    ARCHIVED,
}

data class ClientTaskGroup(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val name: String,
    val description: String?,
    val status: ClientTaskGroupStatus,
    val createdByEmployeeId: UUID,
    val updatedByEmployeeId: UUID,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class ClientTaskGroupItem(
    val id: UUID,
    val companyId: UUID,
    val taskGroupId: UUID,
    val taskCatalogId: UUID,
    val sortOrder: Int,
    val dueOffsetMinutes: Int?,
    val required: Boolean,
    val createdAt: Instant,
)

data class ClientTaskGroupAssignment(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val taskGroupId: UUID,
    val locationId: UUID,
    val siteId: UUID?,
    val createdAt: Instant,
)

@Serializable
data class ClientTaskGroupItemRequest(
    val taskId: String,
    val sortOrder: Int,
    val dueOffsetMinutes: Int? = null,
    val required: Boolean = true,
)

@Serializable
data class ClientTaskGroupAssignmentRequest(
    val locationId: String,
    val siteId: String? = null,
)

@Serializable
data class CreateClientTaskGroupRequest(
    val name: String,
    val description: String? = null,
    val items: List<ClientTaskGroupItemRequest> = emptyList(),
    val assignments: List<ClientTaskGroupAssignmentRequest> = emptyList(),
)

@Serializable
data class UpdateClientTaskGroupRequest(
    val name: String,
    val description: String? = null,
    val status: String,
    val items: List<ClientTaskGroupItemRequest> = emptyList(),
    val assignments: List<ClientTaskGroupAssignmentRequest> = emptyList(),
)

@Serializable
data class ClientTaskGroupItemResponse(
    val taskId: String,
    val taskName: String,
    val taskInstructions: String?,
    val sortOrder: Int,
    val dueOffsetMinutes: Int?,
    val required: Boolean,
)

@Serializable
data class ClientTaskGroupAssignmentResponse(
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,
)

@Serializable
data class ClientTaskGroupResponse(
    val id: String,
    val clientId: String,
    val name: String,
    val description: String?,
    val status: String,
    val items: List<ClientTaskGroupItemResponse>,
    val assignments: List<ClientTaskGroupAssignmentResponse>,
    val createdAt: String,
    val updatedAt: String,
)
