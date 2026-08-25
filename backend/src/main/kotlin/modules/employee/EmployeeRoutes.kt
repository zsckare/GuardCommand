package com.modules.employee

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.employee.branchaccess.EmployeeBranchAccessService
import com.modules.employee.branchaccess.UpdateEmployeeBranchAccessRequest
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.employeeRoutes(
    service: EmployeeService,
    branchAccessService: EmployeeBranchAccessService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {

        route("/api/v1/employees") {

            /*
             * POST /api/v1/employees
             */
            post {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "employee.create",
                )

                val request =
                    call.receive<CreateEmployeeRequest>()

                val employee =
                    service.create(
                        companyId = user.companyId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    employee.toResponse(),
                )
            }

            /*
             * GET /api/v1/employees
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "employee.view",
                )

                val employees =
                    service.findAllByCompany(
                        user.companyId
                    )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    employees,
                )
            }

            /*
             * GET /api/v1/employees/{employeeId}/branches
             *
             * IMPORTANT:
             * This route must stay before
             * /{employeeId} routes if more
             * nested employee routes are added.
             */
            get("/{employeeId}/branches") {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "employee.view",
                )

                val employeeId =
                    call.parameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                            details = mapOf(
                                "employeeId" to
                                        "invalid_format",
                            ),
                        )

                val branchAccess =
                    branchAccessService
                        .findByEmployee(
                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    branchAccess,
                )
            }

            /*
             * PUT /api/v1/employees/{employeeId}/branches
             *
             * Replaces the complete branch
             * access list for the employee.
             */
            put("/{employeeId}/branches") {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "employee.update",
                )

                val employeeId =
                    call.parameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                            details = mapOf(
                                "employeeId" to
                                        "invalid_format",
                            ),
                        )

                val request =
                    call.receive<
                            UpdateEmployeeBranchAccessRequest
                            >()

                val branchAccess =
                    branchAccessService
                        .replace(
                            companyId =
                                user.companyId,

                            employeeId =
                                employeeId,

                            request =
                                request,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    branchAccess,
                )
            }

            /*
             * GET /api/v1/employees/{employeeId}
             */
            get("/{employeeId}") {
                val employeeId =
                    call.parameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                            details = mapOf(
                                "employeeId" to
                                        "invalid_format",
                            ),
                        )

                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "employee.view",
                )

                val employee =
                    service.findById(
                        employeeId
                    )

                call.respond(
                    HttpStatusCode.OK,
                    employee.toResponse(),
                )
            }

            /*
             * PATCH /api/v1/employees/{employeeId}
             */
            patch("/{employeeId}") {
                val employeeId =
                    call.parameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                            details = mapOf(
                                "employeeId" to
                                        "invalid_format",
                            ),
                        )

                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "employee.update",
                )

                val request =
                    call.receive<
                            UpdateEmployeeRequest
                            >()

                val employee =
                    service.update(
                        id = employeeId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    employee.toResponse(),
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