package com.modules.schedule.realtime

import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
import io.ktor.server.routing.Route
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

fun Route.scheduleRealtimeRoutes(
    hub: ScheduleRealtimeHub,
    authenticator: ScheduleRealtimeAuthenticator,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
) {
    val json =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    webSocket(
        "/api/v1/schedule/realtime",
    ) {
        /*
         * Native browser WebSocket cannot attach
         * the REST Authorization header.
         *
         * To avoid exposing the access token in
         * the WebSocket URL, authentication is the
         * mandatory first message. The connection
         * is not registered with any Branch until
         * this message has been fully validated.
         */
        val authenticationFrame =
            withTimeoutOrNull(
                5_000,
            ) {
                incoming.receive()
            }

        val authenticationRequest =
            if (
                authenticationFrame is
                        Frame.Text
            ) {
                try {
                    json.decodeFromString<
                            ScheduleRealtimeAuthenticateRequest
                            >(
                        authenticationFrame
                            .readText(),
                    )
                } catch (
                    _: Throwable,
                ) {
                    null
                }
            } else {
                null
            }

        if (
            authenticationRequest == null ||
            authenticationRequest.type !=
            "AUTHENTICATE" ||
            authenticationRequest.accessToken
                .isBlank()
        ) {
            close(
                CloseReason(
                    code =
                        CloseReason.Codes.VIOLATED_POLICY,
                    message =
                        "Authentication required.",
                ),
            )

            return@webSocket
        }

        val user =
            authenticator
                .authenticate(
                    authenticationRequest
                        .accessToken,
                )

        if (user == null) {
            close(
                CloseReason(
                    code =
                        CloseReason.Codes.VIOLATED_POLICY,
                    message =
                        "Invalid authentication.",
                ),
            )

            return@webSocket
        }

        val branchId =
            authenticationRequest
                .branchId
                .toUUIDOrNull()

        if (branchId == null) {
            close(
                CloseReason(
                    code =
                        CloseReason.Codes.CANNOT_ACCEPT,
                    message =
                        "A valid branchId is required.",
                ),
            )

            return@webSocket
        }

        try {
            authorizationService
                .requirePermission(
                    employeeId =
                        user.employeeId,
                    permission =
                        "schedule.shift.view",
                )

            branchScopeService
                .requireAccess(
                    companyId =
                        user.companyId,
                    employeeId =
                        user.employeeId,
                    branchId =
                        branchId,
                )
        } catch (
            _: Throwable,
        ) {
            close(
                CloseReason(
                    code =
                        CloseReason.Codes.VIOLATED_POLICY,
                    message =
                        "Branch access denied.",
                ),
            )

            return@webSocket
        }

        hub.register(
            companyId =
                user.companyId,
            branchId =
                branchId,
            session =
                this,
        )

        try {
            send(
                Frame.Text(
                    json.encodeToString(
                        ScheduleRealtimeEvent
                            .connected(
                                branchId,
                            ),
                    ),
                ),
            )

            /*
             * Business events are server-owned.
             * Additional client messages are
             * intentionally ignored in V1.
             */
            for (
            frame in incoming
            ) {
                if (
                    frame is Frame.Text
                ) {
                    frame.readText()
                }
            }
        } finally {
            hub.unregister(
                companyId =
                    user.companyId,
                branchId =
                    branchId,
                session =
                    this,
            )
        }
    }
}

private fun String.toUUIDOrNull():
        UUID? =
    try {
        UUID.fromString(
            trim(),
        )
    } catch (
        _: IllegalArgumentException,
    ) {
        null
    }
