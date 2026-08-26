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
import java.time.format.DateTimeParseException
import java.util.UUID

fun Route.scheduleWeekRoutes(
    service: ScheduleWeekStateService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/schedule/weeks") {

            /*
             * POST
             * /api/v1/schedule/weeks/publish
             *
             * Publishes the operational week
             * containing localDateTime.
             *
             * The backend resolves the actual
             * week start using the Company's
             * Schedule Settings.
             */
            post("/publish") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.publish",
                    )

                val request =
                    call.receive<
                            PublishScheduleWeekRequest
                            >()

                val branchId =
                    request.branchId
                        .toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid branch ID.",

                            details =
                                mapOf(
                                    "branchId" to
                                            "invalid_format",
                                ),
                        )

                val localDateTime =
                    request.localDateTime
                        .toLocalDateTime(
                            field =
                                "localDateTime",
                        )

                val result =
                    service.publishWeek(
                        companyId =
                            user.companyId,

                        branchId =
                            branchId,

                        localDateTime =
                            localDateTime,

                        publishedByEmployeeId =
                            user.employeeId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    result.toResponse(),
                )
            }
        }
    }
}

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