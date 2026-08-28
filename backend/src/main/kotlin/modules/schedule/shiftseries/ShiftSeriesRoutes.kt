package com.modules.schedule.shiftseries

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
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.util.UUID

fun Route.shiftSeriesRoutes(
    service: ShiftSeriesService,
    authorizationService: AuthorizationService,
    realtimeHub: ScheduleRealtimeHub,
) {
    authenticate(
        "auth-jwt",
    ) {
        route(
            "/api/v1/schedule/shift-series",
        ) {

            /*
             * GET /api/v1/schedule/shift-series/{seriesId}
             *
             * Loads recurrence settings for editing
             * one occurrence and all future shifts.
             */
            get(
                "/{seriesId}",
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.view",
                    )

                val seriesId =
                    call.parameters[
                        "seriesId"
                    ]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Valid Shift Series ID is required.",

                            details =
                                mapOf(
                                    "seriesId" to
                                            "invalid_uuid",
                                ),
                        )

                call.respond(
                    HttpStatusCode.OK,
                    service.get(
                        companyId =
                            user.companyId,

                        seriesId =
                            seriesId,
                    ),
                )
            }

            /*
             * POST /api/v1/schedule/shift-series/preview
             *
             * Does not create anything.
             * Returns the number of occurrences and
             * availability/conflict warnings.
             */
            post(
                "/preview",
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.view",
                    )

                val request =
                    call.receive<
                            CreateShiftSeriesRequest
                            >()

                val preview =
                    service.preview(
                        companyId =
                            user.companyId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    preview,
                )
            }

            /*
             * POST /api/v1/schedule/shift-series
             *
             * Creates the Shift Series and every
             * generated Shift occurrence in one DB
             * transaction.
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
                            CreateShiftSeriesRequest
                            >()

                val result =
                    service.create(
                        companyId =
                            user.companyId,

                        createdByEmployeeId =
                            user.employeeId,

                        request =
                            request,
                    )

                /*
                 * Existing realtime clients already
                 * understand SHIFT_CREATED, so no new
                 * frontend realtime protocol is
                 * required for phase 2.
                 */
                result.shifts.forEach {
                        details ->

                    realtimeHub.publish(
                        companyId =
                            user.companyId,

                        branchId =
                            details.shift
                                .branchId,

                        event =
                            ScheduleRealtimeEvent
                                .shiftCreated(
                                    branchId =
                                        details.shift
                                            .branchId,

                                    shiftId =
                                        details.shift.id,

                                    actorEmployeeId =
                                        user.employeeId,
                                ),
                    )
                }

                call.respond(
                    HttpStatusCode.Created,
                    result.toResponse(),
                )
            }
            /*
             * POST /api/v1/schedule/shift-series/{seriesId}/future/preview
             *
             * Preview changes from one occurrence
             * forward without modifying schedule.
             */
            post(
                "/{seriesId}/future/preview",
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.view",
                    )

                val seriesId =
                    call.parameters[
                        "seriesId"
                    ]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Valid Shift Series ID is required.",

                            details =
                                mapOf(
                                    "seriesId" to
                                            "invalid_uuid",
                                ),
                        )

                val request =
                    call.receive<
                            UpdateFutureShiftSeriesRequest
                            >()

                val preview =
                    service.previewFuture(
                        companyId =
                            user.companyId,

                        seriesId =
                            seriesId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    preview,
                )
            }

            /*
             * PUT /api/v1/schedule/shift-series/{seriesId}/future
             *
             * Ends the original series immediately
             * before the selected occurrence,
             * cancels/replaces its active future
             * occurrences and creates a new series.
             */
            put(
                "/{seriesId}/future",
            ) {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "schedule.shift.update",
                    )

                val seriesId =
                    call.parameters[
                        "seriesId"
                    ]
                        ?.toUuidOrNull()
                        ?: throw ValidationException(
                            message =
                                "Valid Shift Series ID is required.",

                            details =
                                mapOf(
                                    "seriesId" to
                                            "invalid_uuid",
                                ),
                        )

                val request =
                    call.receive<
                            UpdateFutureShiftSeriesRequest
                            >()

                val result =
                    service.updateFuture(
                        companyId =
                            user.companyId,

                        updatedByEmployeeId =
                            user.employeeId,

                        seriesId =
                            seriesId,

                        request =
                            request,
                    )

                result.cancelledShifts
                    .forEach {
                            shift ->

                        realtimeHub.publish(
                            companyId =
                                user.companyId,

                            branchId =
                                shift.branchId,

                            event =
                                ScheduleRealtimeEvent
                                    .shiftCancelled(
                                        branchId =
                                            shift.branchId,

                                        shiftId =
                                            shift.id,

                                        actorEmployeeId =
                                            user.employeeId,
                                    ),
                        )
                    }

                result.shifts
                    .forEach {
                            details ->

                        realtimeHub.publish(
                            companyId =
                                user.companyId,

                            branchId =
                                details.shift
                                    .branchId,

                            event =
                                ScheduleRealtimeEvent
                                    .shiftCreated(
                                        branchId =
                                            details.shift
                                                .branchId,

                                        shiftId =
                                            details.shift.id,

                                        actorEmployeeId =
                                            user.employeeId,
                                    ),
                        )
                    }

                call.respond(
                    HttpStatusCode.OK,
                    result.toResponse(),
                )
            }

        }
    }
}


private fun String.toUuidOrNull():
        UUID? =
    try {
        UUID.fromString(
            this,
        )
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }
