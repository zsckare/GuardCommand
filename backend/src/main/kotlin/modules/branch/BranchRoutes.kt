package com.modules.branch

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.branchRoutes(
    service: BranchService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/branches") {

            /*
             * GET /api/v1/branches
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "branch.view",
                    )

                val branches =
                    service.findAll(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    branches,
                )
            }

            /*
             * POST /api/v1/branches
             */
            post {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "branch.create",
                    )

                val request =
                    call.receive<
                            CreateBranchRequest
                            >()

                val branch =
                    service.create(
                        companyId =
                            user.companyId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    branch,
                )
            }

            /*
             * GET /api/v1/branches/{branchId}
             */
            get("/{branchId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "branch.view",
                    )

                val branchId =
                    call.parameters[
                        "branchId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid branch ID.",

                            details = mapOf(
                                "branchId" to
                                        "invalid_format",
                            ),
                        )

                val branch =
                    service.findById(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        branchId =
                            branchId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    branch,
                )
            }

            /*
             * PATCH /api/v1/branches/{branchId}
             */
            patch("/{branchId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "branch.update",
                    )

                val branchId =
                    call.parameters[
                        "branchId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid branch ID.",

                            details = mapOf(
                                "branchId" to
                                        "invalid_format",
                            ),
                        )

                val request =
                    call.receive<
                            UpdateBranchRequest
                            >()

                val branch =
                    service.update(
                        companyId =
                            user.companyId,

                        employeeId =
                            user.employeeId,

                        branchId =
                            branchId,

                        request =
                            request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    branch,
                )
            }
        }
    }
}

private fun String.toUUID(): UUID? =
    try {
        UUID.fromString(this)
    } catch (
        _: IllegalArgumentException
    ) {
        null
    }