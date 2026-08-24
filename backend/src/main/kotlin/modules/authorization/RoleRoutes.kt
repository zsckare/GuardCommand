package com.modules.authorization

import com.common.ValidationException
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.roleRoutes(
    roleService: RoleService,
    permissionRepository: PermissionRepository,
    employeeRoleService: EmployeeRoleService,
    authorizationService: AuthorizationService
) {

    authenticate("auth-jwt") {

        route("/api/v1/employees/{employeeId}/roles") {

            get {
                val user =
                    call.authenticatedUser()
                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "permission.view",
                )
                val employeeId =
                    call.parameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message = "Invalid employee ID."
                        )

                val response =
                    employeeRoleService.getRoles(
                        employeeId = employeeId,
                        companyId = user.companyId,
                    )

                call.respond(response)
            }

            put {
                val user =
                    call.authenticatedUser()

                val employeeId =
                    call.parameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message = "Invalid employee ID."
                        )

                val request =
                    call.receive<UpdateEmployeeRolesRequest>()

                val response =
                    employeeRoleService.updateRoles(
                        employeeId = employeeId,
                        companyId = user.companyId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }
        }
        route("/api/v1") {

            get("/permissions") {
                val permissions =
                    permissionRepository
                        .findTenantPermissions()
                        .map { it.toResponse() }

                call.respond(permissions)
            }

            route("/roles") {

                get("/{roleId}/permissions") {
                    val user =
                        call.authenticatedUser()
                    authorizationService.requirePermission(
                        user.employeeId,
                        "role.view",
                    )
                    val roleId =
                        call.parameters["roleId"]
                            ?.toUUID()
                            ?: throw ValidationException(
                                message = "Invalid role ID."
                            )

                    val response =
                        roleService.getPermissions(
                            roleId = roleId,
                            companyId = user.companyId,
                        )

                    call.respond(response)
                }

                put("/{roleId}/permissions") {
                    val user =
                        call.authenticatedUser()
                    authorizationService.requirePermission(
                        user.employeeId,
                        "role.permissions.manage",
                    )
                    val roleId =
                        call.parameters["roleId"]
                            ?.toUUID()
                            ?: throw ValidationException(
                                message = "Invalid role ID."
                            )

                    val request =
                        call.receive<UpdateRolePermissionsRequest>()

                    val response =
                        roleService.updatePermissions(
                            roleId = roleId,
                            companyId = user.companyId,
                            request = request,
                        )

                    call.respond(
                        HttpStatusCode.OK,
                        response,
                    )
                }

                get {
                    val user =
                        call.authenticatedUser()
                    authorizationService.requirePermission(
                        user.employeeId,
                        "role.view",
                    )
                    val roles =
                        roleService
                            .findAll(user.companyId)
                            .map { it.toResponse() }

                    call.respond(roles)
                }

                post {
                    val user =
                        call.authenticatedUser()
                    authorizationService.requirePermission(
                        user.employeeId,
                        "role.create",
                    )
                    val request =
                        call.receive<CreateRoleRequest>()

                    val role =
                        roleService.create(
                            companyId = user.companyId,
                            request = request,
                        )

                    call.respond(
                        HttpStatusCode.Created,
                        role.toResponse(),
                    )
                }

                get("/{roleId}") {
                    val user =
                        call.authenticatedUser()

                    val roleId =
                        call.parameters["roleId"]
                            ?.toUUID()
                            ?: throw ValidationException(
                                message = "Invalid role ID."
                            )

                    val role =
                        roleService.findById(
                            id = roleId,
                            companyId = user.companyId,
                        )

                    call.respond(
                        role.toResponse()
                    )
                }
            }
        }
    }
}

private fun String.toUUID(): UUID? =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        null
    }