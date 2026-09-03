package com.modules.timeoff

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/** Administrative Time Off routes. */
fun Route.timeOffRoutes(
    service: TimeOffService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/time-off") {
            get {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "timeoff.view")

                val employeeId = call.request.queryParameters["employeeId"]?.toUuid("employeeId")
                val status = call.request.queryParameters["status"]?.let {
                    try {
                        TimeOffStatus.valueOf(it.uppercase())
                    } catch (_: IllegalArgumentException) {
                        throw ValidationException(
                            message = "Invalid Time Off status.",
                            details = mapOf("status" to "invalid_value"),
                        )
                    }
                }
                val from = call.request.queryParameters["from"]?.toInstant("from")
                val to = call.request.queryParameters["to"]?.toInstant("to")

                call.respond(
                    service.listForAdmin(
                        companyId = user.companyId,
                        viewerEmployeeId = user.employeeId,
                        employeeId = employeeId,
                        status = status,
                        from = from,
                        to = to,
                    )
                )
            }

            post {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "timeoff.create")
                val response = service.createForAdmin(
                    user.companyId,
                    user.employeeId,
                    call.receive(),
                )
                call.respond(HttpStatusCode.Created, response)
            }

            get("/{timeOffId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "timeoff.view")
                call.respond(
                    service.findForAdmin(
                        user.companyId,
                        user.employeeId,
                        call.timeOffId(),
                    )
                )
            }

            patch("/{timeOffId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "timeoff.update")
                call.respond(
                    service.updateForAdmin(
                        user.companyId,
                        user.employeeId,
                        call.timeOffId(),
                        call.receive(),
                    )
                )
            }

            post("/{timeOffId}/approve") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "timeoff.approve")
                call.respond(
                    service.approve(
                        user.companyId,
                        user.employeeId,
                        call.timeOffId(),
                        call.receive(),
                    )
                )
            }

            post("/{timeOffId}/deny") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "timeoff.deny")
                call.respond(
                    service.deny(
                        user.companyId,
                        user.employeeId,
                        call.timeOffId(),
                        call.receive(),
                    )
                )
            }

            post("/{timeOffId}/cancel") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "timeoff.cancel")
                call.respond(
                    service.cancelForAdmin(
                        user.companyId,
                        user.employeeId,
                        call.timeOffId(),
                        call.receive(),
                    )
                )
            }
        }
    }
}

/** Employee self-service Time Off routes used by Flutter. */
fun Route.mobileTimeOffRoutes(
    service: TimeOffService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/mobile/me/time-off") {
            get {
                val user = call.authenticatedUser()
                call.respond(service.listOwn(user.companyId, user.employeeId))
            }

            post {
                val user = call.authenticatedUser()
                val response = service.createOwn(
                    user.companyId,
                    user.employeeId,
                    call.receive(),
                )
                call.respond(HttpStatusCode.Created, response)
            }

            post("/{timeOffId}/cancel") {
                val user = call.authenticatedUser()
                call.respond(
                    service.cancelOwn(
                        user.companyId,
                        user.employeeId,
                        call.timeOffId(),
                        call.receive(),
                    )
                )
            }
        }
    }
}

private fun io.ktor.server.application.ApplicationCall.timeOffId(): UUID =
    parameters["timeOffId"]?.toUuid("timeOffId")
        ?: throw ValidationException(
            message = "Time Off ID is required.",
            details = mapOf("timeOffId" to "required"),
        )

private fun String.toUuid(field: String): UUID =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        throw ValidationException(
            message = "Invalid $field.",
            details = mapOf(field to "invalid_format"),
        )
    }

private fun String.toInstant(field: String): Instant =
    try {
        Instant.parse(this)
    } catch (_: DateTimeParseException) {
        throw ValidationException(
            message = "$field must be an ISO-8601 UTC timestamp.",
            details = mapOf(field to "invalid_format"),
        )
    }
