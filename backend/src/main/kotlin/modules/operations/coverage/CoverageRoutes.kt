package com.modules.operations.coverage

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
import com.modules.notifications.NotificationService
import com.modules.notifications.NotificationType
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
import java.util.UUID
import java.time.Instant

/**
 * HTTP routes for Operations -> Dispatch / Coverage.
 *
 * Coverage represents the operational workflow around Shifts that require
 * assignment or replacement.
 *
 * Branch Scope is applied both:
 *
 * - when listing OPEN Coverage Cases
 * - when querying replacement candidates
 * - when mutating Coverage through CoverageService
 *
 * Shift assignment changes also publish Schedule realtime events so connected
 * Schedule clients can immediately refresh the affected Branch.
 */
fun Route.coverageRoutes(
    service: CoverageService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
    realtimeHub: ScheduleRealtimeHub,
    notificationService: NotificationService,
) {

    authenticate("auth-jwt") {

        route(
            "/api/v1/operations/coverage",
        ) {

            /**
             * GET
             * /api/v1/operations/coverage
             *
             * Returns OPEN Coverage Cases visible to the authenticated
             * Employee according to Branch Scope.
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId =
                        user.employeeId,

                    permission =
                        "schedule.shift.view",
                )

                /**
                 * Resolve the authenticated Employee's Branch Scope before querying
                 * the Dispatch board.
                 *
                 * CoverageRepository applies these Branch IDs directly in SQL.
                 */
                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId =
                                user.companyId,

                            employeeId =
                                user.employeeId,
                        )

                /**
                 * The Dispatch board uses the enriched Coverage read model instead of
                 * the workflow-oriented CoverageCase model.
                 */
                val coverageBoard =
                    service
                        .findOpenCoverageBoard(
                            companyId =
                                user.companyId,

                            branchIds =
                                accessibleBranchIds,
                        )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    coverageBoard,
                )
            }

            /**
             * GET
             * /api/v1/operations/coverage/history
             *
             * Returns paginated historical Coverage Cases visible to the
             * authenticated Employee according to Branch Scope.
             *
             * By default, History includes COVERED and CANCELLED cases.
             *
             * Optional filters:
             *
             * - from
             * - to
             * - status
             * - branchId
             * - clientId
             * - locationId
             * - page
             * - pageSize
             */
            get(
                "/history",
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

                /**
                 * Resolve Branch Scope before querying History.
                 *
                 * CoverageRepository applies these Branch IDs directly in SQL before
                 * pagination so inaccessible Coverage Cases never enter the result set.
                 */
                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId =
                                user.companyId,

                            employeeId =
                                user.employeeId,
                        )

                /**
                 * Coverage timestamps are persisted as UTC Instants.
                 *
                 * Query parameters therefore use ISO-8601 Instant values such as:
                 *
                 * 2026-08-01T00:00:00Z
                 */
                val from =
                    call.request
                        .queryParameters[
                        "from"
                    ]
                        ?.let { value ->
                            value.toInstantOrNull()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid From date.",

                                    details =
                                        mapOf(
                                            "from" to
                                                    "invalid_format",
                                        ),
                                )
                        }

                val to =
                    call.request
                        .queryParameters[
                        "to"
                    ]
                        ?.let { value ->
                            value.toInstantOrNull()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid To date.",

                                    details =
                                        mapOf(
                                            "to" to
                                                    "invalid_format",
                                        ),
                                )
                        }

                val status =
                    call.request
                        .queryParameters[
                        "status"
                    ]
                        ?.let { value ->
                            value.toCoverageStatusOrNull()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid Coverage status.",

                                    details =
                                        mapOf(
                                            "status" to
                                                    "invalid_value",
                                        ),
                                )
                        }

                val branchId =
                    call.request
                        .queryParameters[
                        "branchId"
                    ]
                        ?.let { value ->
                            value.toUUID()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid Branch ID.",

                                    details =
                                        mapOf(
                                            "branchId" to
                                                    "invalid_format",
                                        ),
                                )
                        }

                val clientId =
                    call.request
                        .queryParameters[
                        "clientId"
                    ]
                        ?.let { value ->
                            value.toUUID()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid Client ID.",

                                    details =
                                        mapOf(
                                            "clientId" to
                                                    "invalid_format",
                                        ),
                                )
                        }

                val locationId =
                    call.request
                        .queryParameters[
                        "locationId"
                    ]
                        ?.let { value ->
                            value.toUUID()
                                ?: throw ValidationException(
                                    message =
                                        "Invalid Location ID.",

                                    details =
                                        mapOf(
                                            "locationId" to
                                                    "invalid_format",
                                        ),
                                )
                        }

                val page =
                    call.request
                        .queryParameters[
                        "page"
                    ]
                        ?.toIntOrNull()
                        ?: 1

                val pageSize =
                    call.request
                        .queryParameters[
                        "pageSize"
                    ]
                        ?.toIntOrNull()
                        ?: 25

                val history =
                    service
                        .findCoverageHistory(
                            companyId =
                                user.companyId,

                            branchIds =
                                accessibleBranchIds,

                            from =
                                from,

                            to =
                                to,

                            status =
                                status,

                            branchId =
                                branchId,

                            clientId =
                                clientId,

                            locationId =
                                locationId,

                            page =
                                page,

                            pageSize =
                                pageSize,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    history,
                )
            }

            /**
             * GET
             * /api/v1/operations/coverage/shifts/{shiftId}/replacement-candidates
             *
             * Returns Employees that can potentially replace the Employee
             * assigned to the specified Shift.
             *
             * Candidates are evaluated by CoverageService using:
             *
             * - Employee ACTIVE status
             * - explicit Employee -> Branch Access
             * - original Employee exclusion
             * - Schedule overlap
             *
             * Employees with a schedule conflict remain in the response with
             * available=false so Dispatch can explain why they cannot be
             * selected.
             */
            get(
                "/shifts/{shiftId}/replacement-candidates",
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

                val shiftId =
                    call.parameters[
                        "shiftId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid Shift ID.",

                            details =
                                mapOf(
                                    "shiftId" to
                                            "invalid_format",
                                ),
                        )

                val candidates =
                    service
                        .findReplacementCandidates(
                            companyId =
                                user.companyId,

                            shiftId =
                                shiftId,

                            requestedByEmployeeId =
                                user.employeeId,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    candidates,
                )
            }

            /**
             * POST
             * /api/v1/operations/coverage/shifts/{shiftId}
             *
             * Opens a Coverage Case for a Shift.
             *
             * Examples:
             *
             * CALL_OUT
             * REPLACEMENT_REQUIRED
             * UNASSIGNED
             */
            post(
                "/shifts/{shiftId}",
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

                val shiftId =
                    call.parameters[
                        "shiftId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid Shift ID.",

                            details =
                                mapOf(
                                    "shiftId" to
                                            "invalid_format",
                                ),
                        )

                val request =
                    call.receive<
                            OpenCoverageCaseRequest
                            >()

                val coverageCase =
                    service
                        .openCoverageCase(
                            companyId =
                                user.companyId,

                            shiftId =
                                shiftId,

                            openedByEmployeeId =
                                user.employeeId,

                            reason =
                                request.reason,

                            notes =
                                request.notes,
                        )

                call.respond(
                    HttpStatusCode.Created,
                    coverageCase.toResponse(),
                )
            }

            /**
             * POST
             * /api/v1/operations/coverage/shifts/{shiftId}/assign
             *
             * Assigns an Employee directly to an implicit UNASSIGNED Shift.
             *
             * CoverageService atomically:
             *
             * - creates an UNASSIGNED Coverage Case
             * - assigns the Employee to the Shift
             * - marks the Coverage Case as COVERED
             *
             * Once committed, SHIFT_UPDATED is published so connected
             * Schedule clients immediately know the Shift assignment changed.
             */
            post(
                "/shifts/{shiftId}/assign",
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

                val shiftId =
                    call.parameters[
                        "shiftId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid Shift ID.",

                            details =
                                mapOf(
                                    "shiftId" to
                                            "invalid_format",
                                ),
                        )

                val request =
                    call.receive<
                            AssignUnassignedShiftRequest
                            >()

                val replacementEmployeeId =
                    request
                        .replacementEmployeeId
                        .toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid replacement Employee ID.",

                            details =
                                mapOf(
                                    "replacementEmployeeId" to
                                            "invalid_format",
                                ),
                        )

                val coverageCase =
                    service
                        .assignUnassignedShift(
                            companyId =
                                user.companyId,

                            shiftId =
                                shiftId,

                            replacementEmployeeId =
                                replacementEmployeeId,

                            assignedByEmployeeId =
                                user.employeeId,
                        )

                /**
                 * The atomic Coverage transaction has committed successfully,
                 * including the Shift Employee assignment.
                 */
                realtimeHub.publish(
                    companyId =
                        user.companyId,

                    branchId =
                        coverageCase.branchId,

                    event =
                        ScheduleRealtimeEvent
                            .shiftUpdated(
                                branchId =
                                    coverageCase.branchId,

                                shiftId =
                                    coverageCase.shiftId,

                                actorEmployeeId =
                                    user.employeeId,
                            ),
                )

                notificationService.tryNotify(
                    companyId = user.companyId,
                    employeeId = coverageCase.replacementEmployeeId,
                    type = NotificationType.COVERAGE_ASSIGNED,
                    title = "Coverage assignment",
                    message = "You have been assigned to cover a shift.",
                    entityType = "SHIFT",
                    entityId = coverageCase.shiftId,
                    actionPath = "/schedule",
                    metadata = mapOf(
                        "coverageCaseId" to coverageCase.id.toString(),
                    ),
                )

                /**
                 * Keep Coverage reassignment behavior consistent with a normal
                 * Schedule reassignment. When an existing Employee is replaced,
                 * that Employee must also be told that the Shift is no longer
                 * assigned to them.
                 *
                 * Mantiene el comportamiento de reasignación de Coverage alineado
                 * con una reasignación normal desde Schedule. Cuando se reemplaza
                 * a un Employee existente, también se le avisa que el Shift ya no
                 * está asignado a él.
                 */
                if (
                    coverageCase.originalEmployeeId != null &&
                    coverageCase.originalEmployeeId != coverageCase.replacementEmployeeId
                ) {
                    notificationService.tryNotify(
                        companyId = user.companyId,
                        employeeId = coverageCase.originalEmployeeId,
                        type = NotificationType.SHIFT_UPDATED,
                        title = "Shift assignment changed",
                        message = "You are no longer assigned to a previously scheduled shift.",
                        entityType = "SHIFT",
                        entityId = coverageCase.shiftId,
                        actionPath = "/schedule",
                        metadata = mapOf(
                            "coverageCaseId" to coverageCase.id.toString(),
                            "source" to "COVERAGE",
                        ),
                    )
                }

                call.respond(
                    HttpStatusCode.OK,
                    coverageCase.toResponse(),
                )
            }

            /**
             * POST
             * /api/v1/operations/coverage/{coverageCaseId}/assign
             *
             * Assigns a replacement Employee to the Shift and marks the
             * Coverage Case as COVERED.
             *
             * Both database operations are atomic inside CoverageService.
             *
             * Once committed, SHIFT_UPDATED is published so connected
             * Schedule clients immediately know the Shift assignment changed.
             */
            post(
                "/{coverageCaseId}/assign",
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

                val coverageCaseId =
                    call.parameters[
                        "coverageCaseId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid Coverage Case ID.",

                            details =
                                mapOf(
                                    "coverageCaseId" to
                                            "invalid_format",
                                ),
                        )

                val request =
                    call.receive<
                            AssignCoverageReplacementRequest
                            >()

                val replacementEmployeeId =
                    request
                        .replacementEmployeeId
                        .toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid replacement Employee ID.",

                            details =
                                mapOf(
                                    "replacementEmployeeId" to
                                            "invalid_format",
                                ),
                        )

                val coverageCase =
                    service
                        .assignReplacement(
                            companyId =
                                user.companyId,

                            coverageCaseId =
                                coverageCaseId,

                            replacementEmployeeId =
                                replacementEmployeeId,

                            assignedByEmployeeId =
                                user.employeeId,
                        )

                /**
                 * The Coverage transaction has completed successfully at this
                 * point, meaning the Shift employee assignment is committed.
                 *
                 * Publish the standard Schedule SHIFT_UPDATED event rather than
                 * introducing a Coverage-specific Shift event.
                 *
                 * Existing Schedule realtime consumers already understand this
                 * event and can simply refresh the affected Shift/Branch.
                 */
                realtimeHub.publish(
                    companyId =
                        user.companyId,

                    branchId =
                        coverageCase.branchId,

                    event =
                        ScheduleRealtimeEvent
                            .shiftUpdated(
                                branchId =
                                    coverageCase.branchId,

                                shiftId =
                                    coverageCase.shiftId,

                                actorEmployeeId =
                                    user.employeeId,
                            ),
                )

                notificationService.tryNotify(
                    companyId = user.companyId,
                    employeeId = coverageCase.replacementEmployeeId,
                    type = NotificationType.COVERAGE_ASSIGNED,
                    title = "Coverage assignment",
                    message = "You have been assigned to cover a shift.",
                    entityType = "SHIFT",
                    entityId = coverageCase.shiftId,
                    actionPath = "/schedule",
                    metadata = mapOf(
                        "coverageCaseId" to coverageCase.id.toString(),
                    ),
                )

                /**
                 * Keep Coverage reassignment behavior consistent with a normal
                 * Schedule reassignment. When an existing Employee is replaced,
                 * that Employee must also be told that the Shift is no longer
                 * assigned to them.
                 *
                 * Mantiene el comportamiento de reasignación de Coverage alineado
                 * con una reasignación normal desde Schedule. Cuando se reemplaza
                 * a un Employee existente, también se le avisa que el Shift ya no
                 * está asignado a él.
                 */
                if (
                    coverageCase.originalEmployeeId != null &&
                    coverageCase.originalEmployeeId != coverageCase.replacementEmployeeId
                ) {
                    notificationService.tryNotify(
                        companyId = user.companyId,
                        employeeId = coverageCase.originalEmployeeId,
                        type = NotificationType.SHIFT_UPDATED,
                        title = "Shift assignment changed",
                        message = "You are no longer assigned to a previously scheduled shift.",
                        entityType = "SHIFT",
                        entityId = coverageCase.shiftId,
                        actionPath = "/schedule",
                        metadata = mapOf(
                            "coverageCaseId" to coverageCase.id.toString(),
                            "source" to "COVERAGE",
                        ),
                    )
                }

                call.respond(
                    HttpStatusCode.OK,
                    coverageCase.toResponse(),
                )
            }

            /**
             * POST
             * /api/v1/operations/coverage/{coverageCaseId}/cancel
             *
             * Cancels an OPEN Coverage Case.
             *
             * Cancelling Coverage does not alter the Shift assignment, so no
             * Schedule SHIFT_UPDATED event is required here.
             */
            post(
                "/{coverageCaseId}/cancel",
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

                val coverageCaseId =
                    call.parameters[
                        "coverageCaseId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid Coverage Case ID.",

                            details =
                                mapOf(
                                    "coverageCaseId" to
                                            "invalid_format",
                                ),
                        )

                val coverageCase =
                    service
                        .cancelCoverageCase(
                            companyId =
                                user.companyId,

                            coverageCaseId =
                                coverageCaseId,

                            cancelledByEmployeeId =
                                user.employeeId,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    coverageCase.toResponse(),
                )
            }
        }
    }
}

/**
 * Parses a UUID path/body value without exposing IllegalArgumentException to
 * the HTTP layer.
 */
private fun String.toUUID():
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

/**
 * Parses an ISO-8601 UTC timestamp without exposing DateTimeParseException
 * to the HTTP layer.
 */
private fun String.toInstantOrNull():
        Instant? =
    try {
        Instant.parse(
            trim(),
        )
    } catch (
        _: Exception,
    ) {
        null
    }

/**
 * Parses CoverageStatus query parameters case-insensitively.
 */
private fun String.toCoverageStatusOrNull():
        CoverageStatus? =
    try {
        CoverageStatus.valueOf(
            trim().uppercase(),
        )
    } catch (
        _: IllegalArgumentException,
    ) {
        null
    }