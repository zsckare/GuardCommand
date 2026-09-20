package com.modules.schedule.week

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.time.LocalDateTime
import java.util.UUID

fun Route.schedulingV2Routes(service: SchedulingV2Service, authorizationService: AuthorizationService) {
    authenticate("auth-jwt") {
        route("/api/v1/schedule/weeks") {
            post("/preflight") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.publish")
                val request = call.receive<SchedulePreflightRequest>()
                val branchId = runCatching { UUID.fromString(request.branchId) }.getOrNull()
                    ?: throw ValidationException(message = "Invalid branch ID.")
                val localDateTime =
                    runCatching { LocalDateTime.parse(request.localDateTime) }.getOrNull() ?: throw ValidationException(
                        message = "Invalid localDateTime."
                    )
                call.respond(HttpStatusCode.OK, service.preflight(user.companyId, branchId, localDateTime))
            }
            post("/copy") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "schedule.shift.create")
                val request = call.receive<CopyScheduleWeekRequest>()
                val branchId = runCatching { UUID.fromString(request.branchId) }.getOrNull()
                    ?: throw ValidationException(message = "Invalid branch ID.")
                val source = runCatching { LocalDateTime.parse(request.sourceLocalDateTime) }.getOrNull()
                    ?: throw ValidationException(message = "Invalid sourceLocalDateTime.")
                val destination = runCatching { LocalDateTime.parse(request.destinationLocalDateTime) }.getOrNull()
                    ?: throw ValidationException(message = "Invalid destinationLocalDateTime.")
                call.respond(
                    HttpStatusCode.OK,
                    service.copyWeek(user.companyId, branchId, source, destination, user.employeeId)
                )
            }
        }
    }
}
