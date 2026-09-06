package com.modules.notifications

import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

enum class NotificationType {
    TIME_OFF_APPROVED,
    TIME_OFF_DENIED,
    TIME_OFF_CANCELLED,
    SHIFT_ASSIGNED,
    SHIFT_UPDATED,
    SHIFT_CANCELLED,
    COVERAGE_ASSIGNED,
    COVERAGE_UPDATED,

    OPEN_SHIFT_REQUESTED,
    OPEN_SHIFT_APPROVED,
    OPEN_SHIFT_REJECTED,

    SHIFT_SWAP_PROPOSED,
    SHIFT_SWAP_REVIEW_REQUIRED,
    SHIFT_SWAP_ACCEPTED,
    SHIFT_SWAP_APPROVED,
    SHIFT_SWAP_REJECTED,
    SHIFT_SWAP_CANCELLED,
}

data class NotificationRecord(
    val id: UUID,
    val companyId: UUID,
    val employeeId: UUID,
    val type: NotificationType,
    val title: String,
    val message: String,
    val entityType: String?,
    val entityId: UUID?,
    val actionPath: String?,
    val metadata: Map<String, String>,
    val readAt: Instant?,
    val createdAt: Instant,
)

@Serializable
data class NotificationResponse(
    val id: String,
    val type: String,
    val title: String,
    val message: String,
    val entityType: String?,
    val entityId: String?,
    val actionPath: String?,
    val metadata: Map<String, String>,
    val isRead: Boolean,
    val readAt: String?,
    val createdAt: String,
)

@Serializable
data class NotificationPageResponse(
    val items: List<NotificationResponse>,
    val page: Int,
    val pageSize: Int,
    val total: Long,
    val unreadCount: Long,
)

@Serializable
data class NotificationUnreadCountResponse(
    val unreadCount: Long,
)

@Serializable
data class NotificationRealtimeAuthenticateRequest(
    val type: String,
    val accessToken: String,
)

@Serializable
data class NotificationRealtimeEvent(
    val type: String,
    val notification: NotificationResponse? = null,
    val unreadCount: Long? = null,
) {
    companion object {
        fun connected(unreadCount: Long) = NotificationRealtimeEvent(
            type = "CONNECTED",
            unreadCount = unreadCount,
        )

        fun created(notification: NotificationResponse, unreadCount: Long) =
            NotificationRealtimeEvent(
                type = "NOTIFICATION_CREATED",
                notification = notification,
                unreadCount = unreadCount,
            )

        fun read(notification: NotificationResponse, unreadCount: Long) =
            NotificationRealtimeEvent(
                type = "NOTIFICATION_READ",
                notification = notification,
                unreadCount = unreadCount,
            )

        fun readAll(unreadCount: Long) = NotificationRealtimeEvent(
            type = "NOTIFICATIONS_READ_ALL",
            unreadCount = unreadCount,
        )
    }
}

fun NotificationRecord.toResponse() = NotificationResponse(
    id = id.toString(),
    type = type.name,
    title = title,
    message = message,
    entityType = entityType,
    entityId = entityId?.toString(),
    actionPath = actionPath,
    metadata = metadata,
    isRead = readAt != null,
    readAt = readAt?.toString(),
    createdAt = createdAt.toString(),
)
