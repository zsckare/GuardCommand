package com.modules.clientportal

import kotlinx.serialization.Serializable

object ClientPortalPermissions {
    const val DASHBOARD = "dashboard"
    const val SCHEDULE = "schedule"
    const val LIVE_OPERATIONS = "live_operations"
    const val DAR = "dar"
    const val INCIDENTS = "incidents"
    const val PATROLS = "patrols"
    const val POST_ORDERS = "post_orders"
    const val INVOICES = "invoices"
    const val DOCUMENTS = "documents"

    val all =
        listOf(
            DASHBOARD,
            SCHEDULE,
            LIVE_OPERATIONS,
            DAR,
            INCIDENTS,
            PATROLS,
            POST_ORDERS,
            INVOICES,
            DOCUMENTS,
        )
}

@Serializable
data class ClientPortalLoginRequest(
    val tenantCode: String,
    val email: String,
    val password: String,
)

@Serializable
data class ClientPortalLoginResponse(
    val accessToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
)

@Serializable
data class ClientPortalMeResponse(
    val id: String,
    val companyId: String,
    val clientId: String,
    val name: String,
    val email: String,
    val clientName: String,
    val permissions: List<String>,
)

@Serializable
data class ClientPortalUserResponse(
    val id: String,
    val clientId: String,
    val name: String,
    val email: String,
    val status: String,
    val permissions: List<String>,
    val lastLoginAt: String?,
    val createdAt: String,
)

@Serializable
data class CreateClientPortalUserRequest(
    val name: String,
    val email: String,
    val password: String,
    val permissions: List<String> = ClientPortalPermissions.all,
)

@Serializable
data class UpdateClientPortalUserRequest(
    val name: String? = null,
    val status: String? = null,
    val password: String? = null,
    val permissions: List<String>? = null,
)

@Serializable
data class ClientPortalDashboardResponse(
    val clientName: String,
    val guardsOnDuty: Int,
    val activeLocations: Int,
    val upcomingShifts: Int,
    val recentDarEntries: Int,
    val recentIncidents: Int,
    val openInvoices: Int,
    val outstandingBalance: String,
)

@Serializable
data class ClientPortalScheduleShiftResponse(
    val id: String,
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,
    val startLocalDateTime: String,
    val endLocalDateTime: String,
    val officerDisplayName: String?,
    val status: String,
)

@Serializable
data class ClientPortalLiveShiftResponse(
    val id: String,
    val locationName: String,
    val siteName: String?,
    val officerDisplayName: String?,
    val startLocalDateTime: String,
    val endLocalDateTime: String,
    val clockedInAt: String?,
    val status: String,
)

@Serializable
data class ClientPortalDarResponse(
    val id: String,
    val shiftId: String,
    val locationName: String,
    val siteName: String?,
    val officerDisplayName: String?,
    val activityType: String,
    val priority: String,
    val occurredAt: String,
    val notes: String,
    val attachmentCount: Int,
)

@Serializable
data class ClientPortalIncidentResponse(
    val id: String,
    val shiftId: String,
    val locationName: String,
    val siteName: String?,
    val officerDisplayName: String?,
    val incidentType: String,
    val severity: String,
    val status: String,
    val occurredAt: String,
    val locationDetails: String?,
    val description: String,
    val actionTaken: String?,
    val attachmentCount: Int,
)

@Serializable
data class ClientPortalPatrolResponse(
    val id: String,
    val shiftId: String,
    val locationName: String,
    val siteName: String?,
    val name: String,
    val status: String,
    val scheduledAt: String?,
    val startedAt: String?,
    val completedAt: String?,
    val checkpointCount: Int,
    val completedCheckpointCount: Int,
)

@Serializable
data class ClientPortalPostOrderResponse(
    val id: String,
    val locationName: String,
    val title: String,
    val versionId: String,
    val versionNumber: Int,
    val originalFileName: String,
    val mimeType: String,
    val publishedAt: String,
)

@Serializable
data class ClientPortalInvoiceResponse(
    val id: String,
    val invoiceNumber: String,
    val periodFrom: String,
    val periodTo: String,
    val invoiceDate: String,
    val dueDate: String?,
    val total: String,
    val paid: String,
    val credits: String,
    val balance: String,
    val paymentStatus: String,
)

@Serializable
data class ClientPortalDocumentResponse(
    val id: String,
    val title: String,
    val description: String?,
    val category: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: String,
)


@Serializable
data class ClientPortalAttachmentResponse(
    val id: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: String,
)

@Serializable
data class ClientPortalPatrolCheckpointResponse(
    val id: String,
    val name: String,
    val status: String,
    val required: Boolean,
    val completedAt: String?,
    val completionNote: String?,
)

@Serializable
data class ClientPortalPatrolDetailResponse(
    val patrol: ClientPortalPatrolResponse,
    val checkpoints: List<ClientPortalPatrolCheckpointResponse>,
)
