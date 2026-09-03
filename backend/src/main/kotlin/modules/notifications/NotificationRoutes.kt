package com.modules.notifications

import com.common.ValidationException
import com.modules.schedule.realtime.ScheduleRealtimeAuthenticator
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/** Personal inbox. No notification-specific permission is required. */
fun Route.notificationRoutes(service: NotificationService) {
    authenticate("auth-jwt") {
        route("/api/v1/me/notifications") {
            get {
                val user = call.authenticatedUser()
                val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
                val pageSize = call.request.queryParameters["pageSize"]?.toIntOrNull() ?: 25
                val unreadOnly = call.request.queryParameters["unreadOnly"]?.toBooleanStrictOrNull() ?: false
                call.respond(service.listMine(user.companyId, user.employeeId, page, pageSize, unreadOnly))
            }
            get("/unread-count") {
                val user = call.authenticatedUser()
                call.respond(service.unreadCount(user.companyId, user.employeeId))
            }
            post("/{notificationId}/read") {
                val user = call.authenticatedUser()
                call.respond(service.markRead(user.companyId, user.employeeId, call.notificationId()))
            }
            post("/read-all") {
                val user = call.authenticatedUser()
                service.markAllRead(user.companyId, user.employeeId)
                call.respond(HttpStatusCode.NoContent)
            }
        }

        // Mobile alias keeps employee self-service routes grouped consistently.
        route("/api/v1/mobile/me/notifications") {
            get {
                val user = call.authenticatedUser()
                val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
                val pageSize = call.request.queryParameters["pageSize"]?.toIntOrNull() ?: 25
                val unreadOnly = call.request.queryParameters["unreadOnly"]?.toBooleanStrictOrNull() ?: false
                call.respond(service.listMine(user.companyId, user.employeeId, page, pageSize, unreadOnly))
            }
            get("/unread-count") {
                val user = call.authenticatedUser()
                call.respond(service.unreadCount(user.companyId, user.employeeId))
            }
            post("/{notificationId}/read") {
                val user = call.authenticatedUser()
                call.respond(service.markRead(user.companyId, user.employeeId, call.notificationId()))
            }
            post("/read-all") {
                val user = call.authenticatedUser()
                service.markAllRead(user.companyId, user.employeeId)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

fun Route.notificationRealtimeRoutes(
    hub: NotificationRealtimeHub,
    authenticator: ScheduleRealtimeAuthenticator,
    repository: NotificationRepository,
) {
    val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    webSocket("/api/v1/notifications/realtime") {
        val frame = withTimeoutOrNull(5_000) { incoming.receive() }
        val request = if (frame is Frame.Text) {
            runCatching {
                json.decodeFromString<NotificationRealtimeAuthenticateRequest>(frame.readText())
            }.getOrNull()
        } else null

        if (request == null || request.type != "AUTHENTICATE" || request.accessToken.isBlank()) {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Authentication required."))
            return@webSocket
        }
        val user = authenticator.authenticate(request.accessToken)
        if (user == null) {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Invalid authentication."))
            return@webSocket
        }

        hub.register(user.employeeId, this)
        try {
            val unread = repository.unreadCount(user.companyId, user.employeeId)
            send(Frame.Text(json.encodeToString(NotificationRealtimeEvent.connected(unread))))
            for (incomingFrame in incoming) {
                if (incomingFrame is Frame.Text) incomingFrame.readText()
            }
        } finally {
            hub.unregister(user.employeeId, this)
        }
    }
}

private fun io.ktor.server.application.ApplicationCall.notificationId(): UUID =
    parameters["notificationId"]?.let {
        runCatching { UUID.fromString(it) }.getOrNull()
    } ?: throw ValidationException(
        message = "Invalid notification ID.",
        details = mapOf("notificationId" to "invalid_format"),
    )
