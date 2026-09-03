package com.modules.schedule.shift

import com.common.ValidationException
import com.modules.attendance.AttendanceActionSource
import com.modules.attendance.AttendanceService
import com.modules.attendance.ShiftAttendanceHistoryResponse
import com.modules.attendance.toResponse
import com.modules.authorization.AuthorizationService
import com.modules.notifications.NotificationService
import com.modules.notifications.NotificationType
import com.modules.schedule.realtime.ScheduleRealtimeEvent
import com.modules.schedule.realtime.ScheduleRealtimeHub
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationRunner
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
    realtimeHub: ScheduleRealtimeHub,
    attendanceService: AttendanceService,
    shiftHoursCalculationRunner: ShiftHoursCalculationRunner,
    notificationService: NotificationService,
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
             * GET /api/v1/schedule/shifts/conflict-check
             *
             * ?employeeId=...
             * &startLocalDateTime=2026-08-27T09:00:00
             * &endLocalDateTime=2026-08-27T17:00:00
             * &excludeShiftId=... (optional, used while editing)
             */
            get("/conflict-check") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "schedule.shift.view",
                    )

                val employeeId =
                    call.request
                        .queryParameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Employee ID is required.",
                            details =
                                mapOf(
                                    "employeeId" to
                                            "required",
                                ),
                        )

                val locationId =
                    call.request
                        .queryParameters["locationId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Location ID is required.",
                            details =
                                mapOf(
                                    "locationId" to
                                            "required",
                                ),
                        )

                val startLocalDateTime =
                    call.request
                        .queryParameters[
                        "startLocalDateTime"
                    ]
                        ?.toLocalDateTime(
                            field =
                                "startLocalDateTime",
                        )
                        ?: throw ValidationException(
                            message =
                                "Shift start date and time is required.",
                            details =
                                mapOf(
                                    "startLocalDateTime" to
                                            "required",
                                ),
                        )

                val endLocalDateTime =
                    call.request
                        .queryParameters[
                        "endLocalDateTime"
                    ]
                        ?.toLocalDateTime(
                            field =
                                "endLocalDateTime",
                        )
                        ?: throw ValidationException(
                            message =
                                "Shift end date and time is required.",
                            details =
                                mapOf(
                                    "endLocalDateTime" to
                                            "required",
                                ),
                        )

                val excludeShiftId =
                    call.request
                        .queryParameters[
                        "excludeShiftId"
                    ]
                        ?.toUUID()

                val result =
                    service
                        .checkEmployeeScheduleConflict(
                            companyId =
                                user.companyId,
                            employeeId =
                                employeeId,
                            locationId =
                                locationId,
                            startLocalDateTime =
                                startLocalDateTime,
                            endLocalDateTime =
                                endLocalDateTime,
                            excludeShiftId =
                                excludeShiftId,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    result,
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

                realtimeHub.publish(
                    companyId =
                        user.companyId,

                    branchId =
                        shift.shift.branchId,

                    event =
                        ScheduleRealtimeEvent
                            .shiftCreated(
                                branchId =
                                    shift.shift.branchId,

                                shiftId =
                                    shift.shift.id,

                                actorEmployeeId =
                                    user.employeeId,
                            ),
                )

                if (shift.shift.publicationStatus == ShiftPublicationStatus.PUBLISHED) {
                    notificationService.tryNotify(
                        companyId = user.companyId,
                        employeeId = shift.shift.employeeId,
                        type = NotificationType.SHIFT_ASSIGNED,
                        title = "New shift assigned",
                        message = "A new shift has been assigned to you.",
                        entityType = "SHIFT",
                        entityId = shift.shift.id,
                        actionPath = "/schedule",
                    )
                }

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
             * GET /api/v1/schedule/shifts/{shiftId}/attendance
             *
             * Returns the immutable Attendance audit trail for the Shift.
             */
            get("/{shiftId}/attendance") {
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
                    call.parameters["shiftId"]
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

                val events =
                    attendanceService
                        .findShiftAttendanceHistory(
                            companyId =
                                user.companyId,
                            shiftId =
                                shiftId,
                        )
                        .map { event ->
                            event.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    ShiftAttendanceHistoryResponse(
                        shiftId =
                            shiftId.toString(),
                        events =
                            events,
                    ),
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

                val previousShift =
                    service.findById(
                        companyId = user.companyId,
                        id = shiftId,
                    )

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

                realtimeHub.publish(
                    companyId =
                        user.companyId,

                    branchId =
                        shift.shift.branchId,

                    event =
                        ScheduleRealtimeEvent
                            .shiftUpdated(
                                branchId =
                                    shift.shift.branchId,

                                shiftId =
                                    shift.shift.id,

                                actorEmployeeId =
                                    user.employeeId,
                            ),
                )

                val previousEmployeeId = previousShift.shift.employeeId
                val currentEmployeeId = shift.shift.employeeId

                if (shift.shift.publicationStatus == ShiftPublicationStatus.PUBLISHED) {
                    if (currentEmployeeId != null) {
                        notificationService.tryNotify(
                            companyId = user.companyId,
                            employeeId = currentEmployeeId,
                            type = if (currentEmployeeId != previousEmployeeId) {
                                NotificationType.SHIFT_ASSIGNED
                            } else {
                                NotificationType.SHIFT_UPDATED
                            },
                            title = if (currentEmployeeId != previousEmployeeId) {
                                "Shift assigned"
                            } else {
                                "Shift updated"
                            },
                            message = if (currentEmployeeId != previousEmployeeId) {
                                "A shift has been assigned to you."
                            } else {
                                "One of your assigned shifts has been updated."
                            },
                            entityType = "SHIFT",
                            entityId = shift.shift.id,
                            actionPath = "/schedule",
                        )
                    }
                    if (previousEmployeeId != null && previousEmployeeId != currentEmployeeId) {
                        notificationService.tryNotify(
                            companyId = user.companyId,
                            employeeId = previousEmployeeId,
                            type = NotificationType.SHIFT_UPDATED,
                            title = "Shift assignment changed",
                            message = "You are no longer assigned to a previously scheduled shift.",
                            entityType = "SHIFT",
                            entityId = shift.shift.id,
                            actionPath = "/schedule",
                        )
                    }
                }

                call.respond(
                    HttpStatusCode.OK,
                    shift.toResponse(),
                )
            }

            /*
             * POST /api/v1/schedule/shifts/{shiftId}/clock-in
             *
             * Performs Clock In for the employee currently assigned to the
             * Shift. Because this action originates from Schedule, the audit
             * event is recorded with WEB_SCHEDULE as its source and the
             * authenticated employee as the actor.
             */
            post("/{shiftId}/clock-in") {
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
                    call.parameters["shiftId"]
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

                val current =
                    service.findById(
                        companyId =
                            user.companyId,
                        id =
                            shiftId,
                    )

                val assignedEmployeeId =
                    current.shift.employeeId
                        ?: throw ValidationException(
                            message =
                                "Shift must be assigned before Clock In.",
                            details =
                                mapOf(
                                    "employeeId" to
                                            "required",
                                ),
                        )

                attendanceService.clockIn(
                    companyId =
                        user.companyId,
                    shiftId =
                        shiftId,
                    employeeId =
                        assignedEmployeeId,
                    performedByEmployeeId =
                        user.employeeId,
                    source =
                        AttendanceActionSource.WEB_SCHEDULE,
                )

                val updated =
                    service.findById(
                        companyId =
                            user.companyId,
                        id =
                            shiftId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    updated.toResponse(),
                )
            }

            /*
             * POST /api/v1/schedule/shifts/{shiftId}/clock-out
             *
             * Uses the same AttendanceService as Mobile, so Schedule cannot
             * bypass attendance state or active-break validation.
             */
            post("/{shiftId}/clock-out") {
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
                    call.parameters["shiftId"]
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

                val current =
                    service.findById(
                        companyId =
                            user.companyId,
                        id =
                            shiftId,
                    )

                val assignedEmployeeId =
                    current.shift.employeeId
                        ?: throw ValidationException(
                            message =
                                "Shift must be assigned before Clock Out.",
                            details =
                                mapOf(
                                    "employeeId" to
                                            "required",
                                ),
                        )

                attendanceService.clockOut(
                    companyId =
                        user.companyId,
                    shiftId =
                        shiftId,
                    employeeId =
                        assignedEmployeeId,
                    performedByEmployeeId =
                        user.employeeId,
                    source =
                        AttendanceActionSource.WEB_SCHEDULE,
                )

                val updated =
                    service.findById(
                        companyId =
                            user.companyId,
                        id =
                            shiftId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    updated.toResponse(),
                )
            }

            /*
             * POST /api/v1/schedule/shifts/{shiftId}/confirm
             *
             * Confirms a historical Shift using its scheduled Location-local
             * start/end as the effective Clock In / Clock Out timestamps. The
             * attendance audit preserves the real confirmation time and actor.
             */
            post("/{shiftId}/confirm") {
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
                    call.parameters["shiftId"]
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

                attendanceService.confirmShift(
                    companyId =
                        user.companyId,
                    shiftId =
                        shiftId,
                    performedByEmployeeId =
                        user.employeeId,
                )

                val updated =
                    service.findById(
                        companyId =
                            user.companyId,
                        id =
                            shiftId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    updated.toResponse(),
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

                realtimeHub.publish(
                    companyId =
                        user.companyId,

                    branchId =
                        shift.shift.branchId,

                    event =
                        ScheduleRealtimeEvent
                            .shiftCancelled(
                                branchId =
                                    shift.shift.branchId,

                                shiftId =
                                    shift.shift.id,

                                actorEmployeeId =
                                    user.employeeId,
                            ),
                )

                notificationService.tryNotify(
                    companyId = user.companyId,
                    employeeId = shift.shift.employeeId,
                    type = NotificationType.SHIFT_CANCELLED,
                    title = "Shift cancelled",
                    message = "One of your assigned shifts has been cancelled.",
                    entityType = "SHIFT",
                    entityId = shift.shift.id,
                    actionPath = "/schedule",
                )

                call.respond(
                    HttpStatusCode.OK,
                    shift.toResponse(),
                )
            }
        }
    }

    /*
 * POST /shift-hours-calculation/test/{shiftId}
 *
 * Development-only endpoint used to manually test the
 * Shift Hours Calculation engine without authentication.
 *
 * Endpoint exclusivo de desarrollo utilizado para probar
 * manualmente el motor de Shift Hours Calculation sin autenticación.
 *
 * This endpoint must not be exposed in production.
 *
 * Este endpoint no debe exponerse en producción.
 */
    post("/shift-hours-calculation/test/{shiftId}") {

        val companyId =
            call.request
                .queryParameters["companyId"]
                ?.toUUID()
                ?: throw ValidationException(
                    message =
                        "Company ID is required.",
                    details =
                        mapOf(
                            "companyId" to
                                    "required_or_invalid",
                        ),
                )

        val shiftId =
            call.parameters["shiftId"]
                ?.toUUID()
                ?: throw ValidationException(
                    message =
                        "Shift ID is required.",
                    details =
                        mapOf(
                            "shiftId" to
                                    "required_or_invalid",
                        ),
                )

        val employeeId =
            call.request
                .queryParameters["employeeId"]
                ?.toUUID()
                ?: throw ValidationException(
                    message =
                        "Employee ID is required.",
                    details =
                        mapOf(
                            "employeeId" to
                                    "required_or_invalid",
                        ),
                )

        /*
         * Execute the calculation with values supplied directly
         * from the development request.
         *
         * Ejecuta el cálculo con valores enviados directamente
         * desde la petición de desarrollo.
         */
        shiftHoursCalculationRunner.run(
            companyId =
                companyId,
            shiftId =
                shiftId,
            previousEmployeeId =
                null,
            currentEmployeeId =
                employeeId,
        )

        call.respond(
            HttpStatusCode.OK,
            mapOf(
                "status" to
                        "calculated",
                "companyId" to
                        companyId.toString(),
                "shiftId" to
                        shiftId.toString(),
                "employeeId" to
                        employeeId.toString(),
            ),
        )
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