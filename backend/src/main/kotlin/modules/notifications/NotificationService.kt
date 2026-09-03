package com.modules.notifications

import com.common.NotFoundException
import java.util.UUID
import org.slf4j.LoggerFactory

class NotificationService(
    private val repository: NotificationRepository,
    private val dispatcher: NotificationDeliveryDispatcher,
    private val realtimeHub: NotificationRealtimeHub,
) {
    private val logger = LoggerFactory.getLogger(NotificationService::class.java)

    suspend fun listMine(
        companyId: UUID,
        employeeId: UUID,
        page: Int,
        pageSize: Int,
        unreadOnly: Boolean,
    ): NotificationPageResponse {
        val safePage = page.coerceAtLeast(1)
        val safePageSize = pageSize.coerceIn(1, 100)
        val (items, total) = repository.findPage(
            companyId, employeeId, safePage, safePageSize, unreadOnly,
        )
        return NotificationPageResponse(
            items = items.map { it.toResponse() },
            page = safePage,
            pageSize = safePageSize,
            total = total,
            unreadCount = repository.unreadCount(companyId, employeeId),
        )
    }

    suspend fun unreadCount(companyId: UUID, employeeId: UUID) =
        NotificationUnreadCountResponse(repository.unreadCount(companyId, employeeId))

    suspend fun markRead(companyId: UUID, employeeId: UUID, id: UUID): NotificationResponse {
        val record = repository.markRead(companyId, employeeId, id)
            ?: throw NotFoundException(
                code = "NOTIFICATION_NOT_FOUND",
                message = "The requested notification does not exist.",
            )
        val unread = repository.unreadCount(companyId, employeeId)
        runCatching {
            realtimeHub.publish(employeeId, NotificationRealtimeEvent.read(record.toResponse(), unread))
        }
        return record.toResponse()
    }

    suspend fun markAllRead(companyId: UUID, employeeId: UUID) {
        repository.markAllRead(companyId, employeeId)
        runCatching {
            realtimeHub.publish(employeeId, NotificationRealtimeEvent.readAll(0))
        }
    }

    /**
     * Domain-safe notification creation. Notification failure never changes the
     * result of the business operation that already committed.
     *
     * Creación segura para dominio. Un fallo de notificación nunca cambia el
     * resultado de la operación de negocio ya confirmada.
     */
    suspend fun tryNotify(
        companyId: UUID,
        employeeId: UUID?,
        type: NotificationType,
        title: String,
        message: String,
        entityType: String? = null,
        entityId: UUID? = null,
        actionPath: String? = null,
        metadata: Map<String, String> = emptyMap(),
    ) {
        if (employeeId == null) return
        runCatching {
            val notification = repository.create(
                companyId = companyId,
                employeeId = employeeId,
                type = type,
                title = title,
                message = message,
                entityType = entityType,
                entityId = entityId,
                actionPath = actionPath,
                metadata = metadata,
            )
            dispatcher.deliver(
                notification,
                repository.unreadCount(companyId, employeeId),
            )
        }.onFailure { error ->
            logger.warn(
                "Notification creation failed type={} employeeId={}",
                type.name,
                employeeId,
                error,
            )
        }
    }
}
