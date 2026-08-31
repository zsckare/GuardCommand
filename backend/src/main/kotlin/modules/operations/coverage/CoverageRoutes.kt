package com.modules.operations.coverage

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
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