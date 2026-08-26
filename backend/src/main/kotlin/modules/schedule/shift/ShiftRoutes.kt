package com.modules.schedule.shift

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.UUID

fun Route.shiftRoutes(
    service: ShiftService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/schedule/shifts") {

            /*
             * GET /api/v1/schedule/shifts
             *
             * Example:
             *
             * /api/v1/schedule/shifts
             * ?branchId=...
             * &from=2026-08-24T00:00:00
             * &to=2026-08-31T00:00:00
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.view",
                    )

                val branchIds =
                    parseBranchIds(
                        call.request
                            .queryParameters
                            .getAll("branchId")
                            ?: emptyList()
                    )

                if (branchIds.isEmpty()) {
                    throw ValidationException(
                        message =
                            "At least one branchId is required.",

                        details =
                            mapOf(
                                "branchId" to
                                        "required",
                            ),
                    )
                }

                val from =
                    call.request
                        .queryParameters["from"]
                        ?.toLocalDateTime(
                            field = "from"
                        )
                        ?: throw ValidationException(
                            message =
                                "Schedule range start is required.",

                            details =
                                mapOf(
                                    "from" to
                                            "required",
                                ),
                        )

                val to =
                    call.request
                        .queryParameters["to"]
                        ?.toLocalDateTime(
                            field = "to"
                        )
                        ?: throw ValidationException(
                            message =
                                "Schedule range end is required.",

                            details =
                                mapOf(
                                    "to" to
                                            "required",
                                ),
                        )

                val shifts =
                    service.findByRange(
                        companyId =
                            user.companyId,

                        branchIds =
                            branchIds,

                        from =
                            from,

                        to =
                            to,
                    )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    shifts,
                )
            }

            /*
             * POST /api/v1/schedule/shifts
             */
            post {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.create",
                    )

                val request =
                    call.receive<
                            CreateShiftRequest
                            >()

                val shift =
                    service.create(
                        companyId =
                            user.companyId,

                        createdByEmployeeId =
                            user.employeeId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    shift.toResponse(),
                )
            }

            /*
             * GET /api/v1/schedule/shifts/{shiftId}
             */
            get("/{shiftId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.view",
                    )

                val shiftId =
                    call.parameters[
                        "shiftId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid shift ID.",

                            details =
                                mapOf(
                                    "shiftId" to
                                            "invalid_format",
                                ),
                        )

                val shift =
                    service.findById(
                        companyId =
                            user.companyId,

                        id =
                            shiftId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    shift.toResponse(),
                )
            }

            /*
             * PUT /api/v1/schedule/shifts/{shiftId}
             *
             * Used both for regular edits and
             * drag-and-drop operations.
             */
            put("/{shiftId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.update",
                    )

                val shiftId =
                    call.parameters[
                        "shiftId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid shift ID.",

                            details =
                                mapOf(
                                    "shiftId" to
                                            "invalid_format",
                                ),
                        )

                val request =
                    call.receive<
                            UpdateShiftRequest
                            >()

                val shift =
                    service.update(
                        companyId =
                            user.companyId,

                        id =
                            shiftId,

                        updatedByEmployeeId =
                            user.employeeId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    shift.toResponse(),
                )
            }

            /*
             * POST
             * /api/v1/schedule/shifts/{shiftId}/cancel
             */
            post("/{shiftId}/cancel") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.cancel",
                    )

                val shiftId =
                    call.parameters[
                        "shiftId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid shift ID.",

                            details =
                                mapOf(
                                    "shiftId" to
                                            "invalid_format",
                                ),
                        )

                val request =
                    call.receive<
                            CancelShiftRequest
                            >()

                val shift =
                    service.cancel(
                        companyId =
                            user.companyId,

                        id =
                            shiftId,

                        updatedByEmployeeId =
                            user.employeeId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    shift.toResponse(),
                )
            }
        }
    }
}

private fun parseBranchIds(
    values: List<String>,
): List<UUID> =
    values.map { value ->
        value.toUUID()
            ?: throw ValidationException(
                message =
                    "Invalid branch ID.",

                details =
                    mapOf(
                        "branchId" to
                                "invalid_format",
                    ),
            )
    }
        .distinct()

private fun String.toUUID():
        UUID? =
    try {
        UUID.fromString(
            trim()
        )
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }

private fun String.toLocalDateTime(
    field: String,
): LocalDateTime =
    try {
        LocalDateTime.parse(
            trim()
        )
    } catch (
        _: DateTimeParseException
    ) {
        throw ValidationException(
            message =
                "Invalid $field.",

            details =
                mapOf(
                    field to
                            "invalid_datetime_format",
                ),
        )
    }