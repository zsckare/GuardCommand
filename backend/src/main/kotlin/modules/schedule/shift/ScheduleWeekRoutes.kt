package com.modules.schedule.week

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.schedule.realtime.ScheduleRealtimeEvent
import com.modules.schedule.realtime.ScheduleRealtimeHub
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.UUID

fun Route.scheduleWeekRoutes(
    service: ScheduleWeekStateService,
    authorizationService: AuthorizationService,
    realtimeHub: ScheduleRealtimeHub,
) {
    authenticate("auth-jwt") {

        route("/api/v1/schedule/weeks") {

            /*
             * ------------------------------------------------
             * Week State
             * ------------------------------------------------
             *
             * GET
             * /api/v1/schedule/weeks/state
             *
             * Example:
             *
             * /api/v1/schedule/weeks/state
             * ?branchId=...
             * &localDateTime=2026-08-27T12:00:00
             *
             * Returns the publication state of the
             * operational week containing
             * localDateTime.
             *
             * Reading the state does not create a
             * ScheduleWeekState row when the week
             * has never been published.
             */

            get("/state") {

                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.publish",
                    )

                val branchId =
                    call.request
                        .queryParameters[
                        "branchId"
                    ]
                        ?.toUUID()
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
                    call.request
                        .queryParameters[
                        "localDateTime"
                    ]
                        ?.toLocalDateTime(
                            field =
                                "localDateTime",
                        )
                        ?: throw ValidationException(
                            message =
                                "localDateTime is required.",

                            details =
                                mapOf(
                                    "localDateTime" to
                                            "required",
                                ),
                        )

                /*
                 * Resolve weekStart separately because
                 * a week that has never been published
                 * does not have a persisted state row.
                 */

                val weekStart =
                    service.resolveWeekStart(
                        companyId =
                            user.companyId,

                        localDateTime =
                            localDateTime,
                    )

                val state =
                    service.findWeekState(
                        companyId =
                            user.companyId,

                        branchId =
                            branchId,

                        localDateTime =
                            localDateTime,
                    )

                val response =
                    state
                        ?.toResponse()
                        ?: ScheduleWeekStateResponse(
                            branchId =
                                branchId.toString(),

                            weekStart =
                                weekStart.toString(),

                            published =
                                false,

                            publishedAt =
                                null,

                            publishedByEmployeeId =
                                null,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }

            /*
             * ------------------------------------------------
             * Publish Week
             * ------------------------------------------------
             *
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

                realtimeHub.publish(
                    companyId =
                        user.companyId,
                    branchId =
                        branchId,
                    event =
                        ScheduleRealtimeEvent
                            .weekPublished(
                                branchId =
                                    branchId,
                                actorEmployeeId =
                                    user.employeeId,
                            ),
                )

                call.respond(
                    HttpStatusCode.OK,
                    result.toResponse(),
                )
            }

            /*
             * ------------------------------------------------
             * Unpublish Week
             * ------------------------------------------------
             *
             * POST
             * /api/v1/schedule/weeks/unpublish
             *
             * Returns the operational week
             * containing localDateTime to
             * unpublished state.
             *
             * ACTIVE PUBLISHED Shifts belonging
             * to the operational week return
             * to DRAFT.
             */

            post("/unpublish") {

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
                            UnpublishScheduleWeekRequest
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
                    service.unpublishWeek(
                        companyId =
                            user.companyId,

                        branchId =
                            branchId,

                        localDateTime =
                            localDateTime,

                        updatedByEmployeeId =
                            user.employeeId,
                    )

                realtimeHub.publish(
                    companyId =
                        user.companyId,
                    branchId =
                        branchId,
                    event =
                        ScheduleRealtimeEvent
                            .weekUnpublished(
                                branchId =
                                    branchId,
                                actorEmployeeId =
                                    user.employeeId,
                            ),
                )

                call.respond(
                    HttpStatusCode.OK,
                    result.toResponse(),
                )
            }
        }
    }
}

/*
 * ------------------------------------------------
 * UUID Parser
 * ------------------------------------------------
 */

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

/*
 * ------------------------------------------------
 * LocalDateTime Parser
 * ------------------------------------------------
 */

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