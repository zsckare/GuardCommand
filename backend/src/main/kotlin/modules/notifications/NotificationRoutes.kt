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
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Personal notification inbox routes.
 *
 * No notification-specific permission is required because every operation
 * is scoped to the authenticated employee.
 *
 * Rutas del buzón personal de notificaciones.
 *
 * No se requiere un permiso específico de notificaciones porque todas
 * las operaciones están limitadas al empleado autenticado.
 */
fun Route.notificationRoutes(
    service: NotificationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/me/notifications") {

            get {
                val user =
                    call.authenticatedUser()

                val page =
                    call.request.queryParameters["page"]
                        ?.toIntOrNull()
                        ?: 1

                val pageSize =
                    call.request.queryParameters["pageSize"]
                        ?.toIntOrNull()
                        ?: 25

                val unreadOnly =
                    call.request.queryParameters["unreadOnly"]
                        ?.toBooleanStrictOrNull()
                        ?: false

                call.respond(
                    service.listMine(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        page = page,
                        pageSize = pageSize,
                        unreadOnly = unreadOnly,
                    ),
                )
            }

            get("/unread-count") {
                val user =
                    call.authenticatedUser()

                call.respond(
                    service.unreadCount(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                    ),
                )
            }

            post("/{notificationId}/read") {
                val user =
                    call.authenticatedUser()

                call.respond(
                    service.markRead(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        id = call.notificationId(),
                    ),
                )
            }

            post("/read-all") {
                val user =
                    call.authenticatedUser()

                service.markAllRead(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                )

                call.respond(
                    HttpStatusCode.NoContent,
                )
            }
        }

        /**
         * Mobile self-service notification routes.
         *
         * No granular notification permissions are required. The authenticated
         * employee can only access their own notifications.
         *
         * Rutas de autoservicio de notificaciones para Mobile.
         *
         * No requieren permisos granulares. El empleado autenticado solamente
         * puede acceder a sus propias notificaciones.
         */
        route("/api/v1/mobile/me/notifications") {

            get {
                val user =
                    call.authenticatedUser()

                val page =
                    call.request.queryParameters["page"]
                        ?.toIntOrNull()
                        ?: 1

                val pageSize =
                    call.request.queryParameters["pageSize"]
                        ?.toIntOrNull()
                        ?: 25

                val unreadOnly =
                    call.request.queryParameters["unreadOnly"]
                        ?.toBooleanStrictOrNull()
                        ?: false

                call.respond(
                    service.listMine(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        page = page,
                        pageSize = pageSize,
                        unreadOnly = unreadOnly,
                    ),
                )
            }

            get("/unread-count") {
                val user =
                    call.authenticatedUser()

                call.respond(
                    service.unreadCount(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                    ),
                )
            }

            post("/{notificationId}/read") {
                val user =
                    call.authenticatedUser()

                call.respond(
                    service.markRead(
                        companyId = user.companyId,
                        employeeId = user.employeeId,
                        id = call.notificationId(),
                    ),
                )
            }

            post("/read-all") {
                val user =
                    call.authenticatedUser()

                service.markAllRead(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                )

                call.respond(
                    HttpStatusCode.NoContent,
                )
            }
        }
    }
}

/**
 * Notification realtime WebSocket.
 *
 * The socket authenticates through the first AUTHENTICATE frame.
 *
 * WebSocket realtime de notificaciones.
 *
 * El socket se autentica mediante el primer frame AUTHENTICATE.
 */
fun Route.notificationRealtimeRoutes(
    hub: NotificationRealtimeHub,
    authenticator: ScheduleRealtimeAuthenticator,
    repository: NotificationRepository,
) {
    val json =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    webSocket(
        "/api/v1/notifications/realtime",
    ) {

        /**
         * Wait briefly for the authentication frame.
         *
         * Esperamos brevemente el frame de autenticación.
         */
        val frame =
            try {
                withTimeoutOrNull(
                    5_000,
                ) {
                    incoming.receive()
                }
            } catch (_: ClosedReceiveChannelException) {
                /**
                 * The browser/app closed the socket before authenticating.
                 * This is a normal disconnect.
                 *
                 * El navegador/app cerró el socket antes de autenticarse.
                 * Es una desconexión normal.
                 */
                return@webSocket
            }

        val request =
            if (frame is Frame.Text) {
                runCatching {
                    json.decodeFromString<NotificationRealtimeAuthenticateRequest>(
                        frame.readText(),
                    )
                }.getOrNull()
            } else {
                null
            }

        if (
            request == null ||
            request.type != "AUTHENTICATE" ||
            request.accessToken.isBlank()
        ) {
            close(
                CloseReason(
                    CloseReason.Codes.VIOLATED_POLICY,
                    "Authentication required.",
                ),
            )

            return@webSocket
        }

        val user =
            authenticator.authenticate(
                request.accessToken,
            )

        if (user == null) {
            close(
                CloseReason(
                    CloseReason.Codes.VIOLATED_POLICY,
                    "Invalid authentication.",
                ),
            )

            return@webSocket
        }

        /**
         * Register the connection for the authenticated employee.
         *
         * Registramos la conexión para el empleado autenticado.
         */
        hub.register(
            employeeId = user.employeeId,
            session = this,
        )

        try {
            /**
             * Immediately synchronize the unread counter.
             *
             * Sincronizamos inmediatamente el contador de no leídas.
             */
            val unread =
                repository.unreadCount(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                )

            send(
                Frame.Text(
                    json.encodeToString(
                        NotificationRealtimeEvent.connected(
                            unreadCount = unread,
                        ),
                    ),
                ),
            )

            /**
             * Keep the connection open.
             *
             * Browser refreshes, React unmounts, navigation and application
             * shutdown can close this channel normally.
             *
             * Mantenemos abierta la conexión.
             *
             * Un refresh, desmontar React, navegar o cerrar la aplicación
             * puede cerrar este canal de manera normal.
             */
            try {
                for (incomingFrame in incoming) {
                    if (incomingFrame is Frame.Text) {
                        incomingFrame.readText()
                    }
                }
            } catch (_: ClosedReceiveChannelException) {
                // Normal WebSocket disconnect.
                // Desconexión normal del WebSocket.
            }
        } finally {
            /**
             * Always unregister the socket.
             *
             * Siempre eliminamos el socket registrado.
             */
            hub.unregister(
                employeeId = user.employeeId,
                session = this,
            )
        }
    }
}

/**
 * Reads notificationId from the current route and validates it as UUID.
 *
 * Obtiene notificationId de la ruta actual y lo valida como UUID.
 */
private fun io.ktor.server.application.ApplicationCall.notificationId(): UUID =
    parameters["notificationId"]
        ?.let {
            runCatching {
                UUID.fromString(
                    it,
                )
            }.getOrNull()
        }
        ?: throw ValidationException(
            message = "Invalid notification ID.",
            details = mapOf(
                "notificationId" to "invalid_format",
            ),
        )