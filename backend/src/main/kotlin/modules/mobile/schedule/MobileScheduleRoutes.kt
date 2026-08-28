package com.modules.mobile.schedule

import com.common.ValidationException
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.UUID

/** Mobile employee schedule and attendance endpoints. */
fun Route.mobileScheduleRoutes(
    service: MobileScheduleService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/mobile/me/shifts") {

            /**
             * GET /api/v1/mobile/me/shifts?from=...&to=...
             *
             * No employeeId is accepted here. Ownership comes from the JWT.
             */
            get {
                val user = call.authenticatedUser()

                val from = call.request.queryParameters["from"]
                    ?.toLocalDateTime("from")
                    ?: throw ValidationException(
                        message = "Schedule range start is required.",
                        details = mapOf("from" to "required"),
                    )

                val to = call.request.queryParameters["to"]
                    ?.toLocalDateTime("to")
                    ?: throw ValidationException(
                        message = "Schedule range end is required.",
                        details = mapOf("to" to "required"),
                    )

                val shifts = service.findMyShifts(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    from = from,
                    to = to,
                )

                call.respond(HttpStatusCode.OK, shifts)
            }

            /** GET /api/v1/mobile/me/shifts/{shiftId} */
            get("/{shiftId}") {
                val user = call.authenticatedUser()
                val shiftId = call.requireShiftId()

                val shift = service.findMyShiftById(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.respond(HttpStatusCode.OK, shift)
            }

            /**
             * POST /api/v1/mobile/me/shifts/{shiftId}/confirm
             */
            post("/{shiftId}/confirm") {
                val user = call.authenticatedUser()
                val shiftId = call.requireShiftId()

                val shift = service.confirmShift(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.respond(HttpStatusCode.OK, shift)
            }

            /**
             * POST /api/v1/mobile/me/shifts/{shiftId}/clock-in
             *
             * No timestamp is accepted from the device. Server UTC is used.
             */
            post("/{shiftId}/clock-in") {
                val user = call.authenticatedUser()
                val shiftId = call.requireShiftId()

                val shift = service.clockIn(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.respond(HttpStatusCode.OK, shift)
            }


            /**
             * POST /api/v1/mobile/me/shifts/{shiftId}/breaks/{breakId}/clock-in
             */
            post("/{shiftId}/breaks/{breakId}/clock-in") {
                val user = call.authenticatedUser()
                val shiftId = call.requireShiftId()
                val breakId = call.requireBreakId()

                val shift = service.clockInBreak(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = shiftId,
                    breakId = breakId,
                )

                call.respond(HttpStatusCode.OK, shift)
            }

            /**
             * POST /api/v1/mobile/me/shifts/{shiftId}/breaks/{breakId}/clock-out
             */
            post("/{shiftId}/breaks/{breakId}/clock-out") {
                val user = call.authenticatedUser()
                val shiftId = call.requireShiftId()
                val breakId = call.requireBreakId()

                val shift = service.clockOutBreak(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = shiftId,
                    breakId = breakId,
                )

                call.respond(HttpStatusCode.OK, shift)
            }

            /** POST /api/v1/mobile/me/shifts/{shiftId}/clock-out */
            post("/{shiftId}/clock-out") {
                val user = call.authenticatedUser()
                val shiftId = call.requireShiftId()

                val shift = service.clockOut(
                    companyId = user.companyId,
                    employeeId = user.employeeId,
                    shiftId = shiftId,
                )

                call.respond(HttpStatusCode.OK, shift)
            }
        }
    }
}

private fun ApplicationCall.requireShiftId(): UUID =
    parameters["shiftId"]
        ?.toUuidOrNull()
        ?: throw ValidationException(
            message = "Invalid shift ID.",
            details = mapOf("shiftId" to "invalid"),
        )

private fun ApplicationCall.requireBreakId(): UUID =
    parameters["breakId"]
        ?.toUuidOrNull()
        ?: throw ValidationException(
            message = "Invalid break ID.",
            details = mapOf("breakId" to "invalid"),
        )

private fun String.toLocalDateTime(field: String): LocalDateTime =
    try {
        LocalDateTime.parse(this)
    } catch (_: DateTimeParseException) {
        throw ValidationException(
            message = "Invalid $field date and time.",
            details = mapOf(field to "invalid"),
        )
    }

private fun String.toUuidOrNull(): UUID? =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        null
    }
