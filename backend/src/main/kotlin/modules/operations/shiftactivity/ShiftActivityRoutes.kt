package com.modules.operations.shiftactivity

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.UUID

fun Route.shiftActivityRoutes(
    service: ShiftActivityService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/operations/shift-activity") {
            get {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.view",
                )

                val query = call.request.queryParameters

                val from = query["from"]?.toLocalDateTime("from")
                    ?: required("from")
                val to = query["to"]?.toLocalDateTime("to")
                    ?: required("to")

                val status = query["status"]?.let { raw ->
                    try {
                        ShiftLifecycleStatus.valueOf(raw.trim().uppercase())
                    } catch (_: IllegalArgumentException) {
                        throw ValidationException(
                            message = "Invalid Shift Activity status.",
                            details = mapOf("status" to "invalid"),
                        )
                    }
                }

                val result = service.find(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    from = from,
                    to = to,
                    branchId = query["branchId"]?.toUUID("branchId"),
                    clientId = query["clientId"]?.toUUID("clientId"),
                    locationId = query["locationId"]?.toUUID("locationId"),
                    siteId = query["siteId"]?.toUUID("siteId"),
                    employeeId = query["employeeId"]?.toUUID("employeeId"),
                    lifecycleStatus = status,
                    page = query["page"]?.toPositiveInt("page") ?: 1,
                    pageSize = query["pageSize"]?.toPositiveInt("pageSize") ?: 50,
                )

                call.respond(HttpStatusCode.OK, result)
            }

            /** Read-only administrative detail for one operational Shift. */
            get("/{shiftId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "schedule.shift.view",
                )

                val shiftId = call.parameters["shiftId"]?.toUUID("shiftId")
                    ?: required("shiftId")

                val result = service.findDetail(
                    companyId = user.companyId,
                    requestingEmployeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.respond(HttpStatusCode.OK, result)
            }
        }
    }
}

private fun required(field: String): Nothing =
    throw ValidationException(
        message = "$field is required.",
        details = mapOf(field to "required"),
    )

private fun String.toLocalDateTime(field: String): LocalDateTime =
    try {
        LocalDateTime.parse(this)
    } catch (_: DateTimeParseException) {
        throw ValidationException(
            message = "$field must be a valid local date and time.",
            details = mapOf(field to "invalid"),
        )
    }

private fun String.toUUID(field: String): UUID =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        throw ValidationException(
            message = "$field must be a valid UUID.",
            details = mapOf(field to "invalid"),
        )
    }

private fun String.toPositiveInt(field: String): Int =
    toIntOrNull()?.takeIf { it > 0 }
        ?: throw ValidationException(
            message = "$field must be a positive integer.",
            details = mapOf(field to "invalid"),
        )
