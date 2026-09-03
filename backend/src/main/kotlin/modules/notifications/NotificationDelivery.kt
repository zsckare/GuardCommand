package com.modules.notifications

import org.slf4j.LoggerFactory

/**
 * Push is intentionally behind a gateway so Firebase/FCM can be added later
 * without coupling domain modules to the provider.
 *
 * Push queda detrás de un gateway para integrar Firebase/FCM posteriormente
 * sin acoplar los módulos de dominio al proveedor.
 */
interface PushNotificationGateway {
    suspend fun deliver(notification: NotificationRecord)
}

class DisabledPushNotificationGateway : PushNotificationGateway {
    override suspend fun deliver(notification: NotificationRecord) = Unit
}

class NotificationDeliveryDispatcher(
    private val realtimeHub: NotificationRealtimeHub,
    private val pushGateway: PushNotificationGateway,
    private val pushEnabled: Boolean,
) {
    private val logger = LoggerFactory.getLogger(NotificationDeliveryDispatcher::class.java)

    suspend fun deliver(notification: NotificationRecord, unreadCount: Long) {
        // Realtime delivery is best-effort; persistence is already complete.
        // Realtime es best-effort; la persistencia ya terminó.
        runCatching {
            realtimeHub.publish(
                notification.employeeId,
                NotificationRealtimeEvent.created(notification.toResponse(), unreadCount),
            )
        }.onFailure { error ->
            logger.warn("Notification realtime delivery failed for {}", notification.id, error)
        }
        if (pushEnabled) {
            runCatching { pushGateway.deliver(notification) }
                .onFailure { error ->
                    logger.warn("Notification push delivery failed for {}", notification.id, error)
                }
        }
    }
}
