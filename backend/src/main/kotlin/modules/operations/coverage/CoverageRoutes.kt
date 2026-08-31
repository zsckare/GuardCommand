package com.modules.operations.coverage

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.branch.BranchScopeService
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
 * Administrative Dispatch / Coverage routes.
 *
 * Coverage represents the workflow around Shifts that require assignment
 * or replacement. The Shift remains the source of truth for the actual
 * Employee assignment.
 */
fun Route.coverageRoutes(
    service: CoverageService,
    authorizationService: AuthorizationService,
    branchScopeService: BranchScopeService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/operations/coverage",
        ) {

            /**
             * GET /api/v1/operations/coverage
             *
             * Returns only OPEN Coverage Cases that belong to Branches the
             * authenticated Employee is allowed to access.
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

                /**
                 * Resolve the Branches visible to the authenticated Employee.
                 *
                 * SUPER_ADMIN and TENANT_ADMINISTRATOR receive all Company
                 * Branches. Other Employees receive only their explicitly
                 * assigned Branches.
                 */
                val accessibleBranchIds =
                    branchScopeService
                        .findAccessibleBranchIds(
                            companyId =
                                user.companyId,
                            employeeId =
                                user.employeeId,
                        )

                val coverageCases =
                    service
                        .findOpenCoverageCases(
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
                    coverageCases,
                )
            }

            /**
             * POST /api/v1/operations/coverage/shifts/{shiftId}
             *
             * Opens a Coverage Case for a Shift.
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
                                "Invalid shift ID.",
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
             * POST /api/v1/operations/coverage/{coverageCaseId}/assign
             *
             * Assigns a replacement Employee to the Shift and marks the
             * Coverage Case as COVERED.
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

                call.respond(
                    HttpStatusCode.OK,
                    coverageCase.toResponse(),
                )
            }

            /**
             * POST /api/v1/operations/coverage/{coverageCaseId}/cancel
             *
             * Cancels an OPEN Coverage Case without modifying the current
             * Shift Employee assignment.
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
 * Parses a String as UUID without leaking IllegalArgumentException
 * into the HTTP route.
 */
private fun String.toUUID(): UUID? =
    try {
        UUID.fromString(this)
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }