package com.modules.schedule.realtime

import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.websocket.Frame
import io.ktor.websocket.send
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class ScheduleRealtimeChannel(
    val companyId: UUID,
    val branchId: UUID,
)

class ScheduleRealtimeHub(
    private val json: Json =
        Json {
            encodeDefaults = true
        },
) {
    private val connections =
        ConcurrentHashMap<
                ScheduleRealtimeChannel,
                MutableSet<DefaultWebSocketServerSession>
                >()

    fun register(
        companyId: UUID,
        branchId: UUID,
        session: DefaultWebSocketServerSession,
    ) {
        val channel =
            ScheduleRealtimeChannel(
                companyId = companyId,
                branchId = branchId,
            )

        connections
            .computeIfAbsent(
                channel,
            ) {
                ConcurrentHashMap
                    .newKeySet()
            }
            .add(
                session,
            )
    }

    fun unregister(
        companyId: UUID,
        branchId: UUID,
        session: DefaultWebSocketServerSession,
    ) {
        val channel =
            ScheduleRealtimeChannel(
                companyId = companyId,
                branchId = branchId,
            )

        val channelConnections =
            connections[channel]
                ?: return

        channelConnections.remove(
            session,
        )

        if (
            channelConnections.isEmpty()
        ) {
            connections.remove(
                channel,
                channelConnections,
            )
        }
    }

    suspend fun publish(
        companyId: UUID,
        branchId: UUID,
        event: ScheduleRealtimeEvent,
    ) {
        val channel =
            ScheduleRealtimeChannel(
                companyId = companyId,
                branchId = branchId,
            )

        val channelConnections =
            connections[channel]
                ?.toList()
                ?: return

        val payload =
            json.encodeToString(
                event,
            )

        for (
        connection in
        channelConnections
        ) {
            try {
                connection.send(
                    Frame.Text(
                        payload,
                    ),
                )
            } catch (
                _: Throwable,
            ) {
                unregister(
                    companyId = companyId,
                    branchId = branchId,
                    session = connection,
                )
            }
        }
    }
}
