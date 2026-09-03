package com.modules.notifications

import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.websocket.Frame
import io.ktor.websocket.send
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Employee-scoped realtime hub. / Hub realtime aislado por empleado. */
class NotificationRealtimeHub(
    private val json: Json = Json { encodeDefaults = true },
) {
    private val connections = ConcurrentHashMap<UUID, MutableSet<DefaultWebSocketServerSession>>()

    fun register(employeeId: UUID, session: DefaultWebSocketServerSession) {
        connections.computeIfAbsent(employeeId) { ConcurrentHashMap.newKeySet() }.add(session)
    }

    fun unregister(employeeId: UUID, session: DefaultWebSocketServerSession) {
        val employeeConnections = connections[employeeId] ?: return
        employeeConnections.remove(session)
        if (employeeConnections.isEmpty()) connections.remove(employeeId, employeeConnections)
    }

    suspend fun publish(employeeId: UUID, event: NotificationRealtimeEvent) {
        val sessions = connections[employeeId]?.toList() ?: return
        val payload = json.encodeToString(event)
        sessions.forEach { session ->
            try {
                session.send(Frame.Text(payload))
            } catch (_: Throwable) {
                unregister(employeeId, session)
            }
        }
    }
}
