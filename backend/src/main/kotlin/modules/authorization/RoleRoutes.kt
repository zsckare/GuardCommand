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
    authorizationService: AuthorizationService,
) {

    authenticate("auth-jwt") {

        /*
         * Employee Role assignments.
         */
        route(
            "/api/v1/employees/{employeeId}/roles"
        ) {

            /*
             * GET /api/v1/employees/{employeeId}/roles
             */
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "role.view",
                    )

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                        )

                val response =
                    employeeRoleService
                        .getRoles(
                            employeeId =
                                employeeId,

                            companyId =
                                user.companyId,

                            currentEmployeeId =
                                user.employeeId,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }

            /*
             * PUT /api/v1/employees/{employeeId}/roles
             */
            put {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "employee.roles.manage",
                    )

                val employeeId =
                    call.parameters[
                        "employeeId"
                    ]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID.",
                        )

                val request =
                    call.receive<
                            UpdateEmployeeRolesRequest
                            >()

                val response =
                    employeeRoleService
                        .updateRoles(
                            employeeId =
                                employeeId,

                            companyId =
                                user.companyId,

                            currentEmployeeId =
                                user.employeeId,

                            request =
                                request,
                        )

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }
        }

        route("/api/v1") {

            /*
             * GET /api/v1/permissions
             */
            get("/permissions") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,

                        permission =
                            "permission.view",
                    )

                val permissions =
                    permissionRepository
                        .findTenantPermissions()
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    permissions,
                )
            }

            route("/roles") {

                /*
                 * GET /api/v1/roles/{roleId}/permissions
                 */
                get(
                    "/{roleId}/permissions"
                ) {
                    val user =
                        call.authenticatedUser()

                    authorizationService
                        .requirePermission(
                            employeeId =
                                user.employeeId,

                            permission =
                                "role.view",
                        )

                    val roleId =
                        call.parameters[
                            "roleId"
                        ]
                            ?.toUUID()
                            ?: throw ValidationException(
                                message =
                                    "Invalid role ID.",
                            )

                    val response =
                        roleService
                            .getPermissions(
                                roleId =
                                    roleId,

                                companyId =
                                    user.companyId,
                            )

                    call.respond(
                        HttpStatusCode.OK,
                        response,
                    )
                }

                /*
                 * PUT /api/v1/roles/{roleId}/permissions
                 */
                put(
                    "/{roleId}/permissions"
                ) {
                    val user =
                        call.authenticatedUser()

                    authorizationService
                        .requirePermission(
                            employeeId =
                                user.employeeId,

                            permission =
                                "role.permissions.manage",
                        )

                    val roleId =
                        call.parameters[
                            "roleId"
                        ]
                            ?.toUUID()
                            ?: throw ValidationException(
                                message =
                                    "Invalid role ID.",
                            )

                    val request =
                        call.receive<
                                UpdateRolePermissionsRequest
                                >()

                    val response =
                        roleService
                            .updatePermissions(
                                roleId =
                                    roleId,

                                companyId =
                                    user.companyId,

                                request =
                                    request,
                            )

                    call.respond(
                        HttpStatusCode.OK,
                        response,
                    )
                }

                /*
                 * GET /api/v1/roles
                 */
                get {
                    val user =
                        call.authenticatedUser()

                    authorizationService
                        .requirePermission(
                            employeeId =
                                user.employeeId,

                            permission =
                                "role.view",
                        )

                    val roles =
                        roleService
                            .findAll(
                                user.companyId
                            )
                            .map {
                                it.toResponse()
                            }

                    call.respond(
                        HttpStatusCode.OK,
                        roles,
                    )
                }

                /*
                 * POST /api/v1/roles
                 */
                post {
                    val user =
                        call.authenticatedUser()

                    authorizationService
                        .requirePermission(
                            employeeId =
                                user.employeeId,

                            permission =
                                "role.create",
                        )

                    val request =
                        call.receive<
                                CreateRoleRequest
                                >()

                    val role =
                        roleService.create(
                            companyId =
                                user.companyId,

                            request =
                                request,
                        )

                    call.respond(
                        HttpStatusCode.Created,
                        role.toResponse(),
                    )
                }

                /*
                 * GET /api/v1/roles/{roleId}
                 */
                get("/{roleId}") {
                    val user =
                        call.authenticatedUser()

                    authorizationService
                        .requirePermission(
                            employeeId =
                                user.employeeId,

                            permission =
                                "role.view",
                        )

                    val roleId =
                        call.parameters[
                            "roleId"
                        ]
                            ?.toUUID()
                            ?: throw ValidationException(
                                message =
                                    "Invalid role ID.",
                            )

                    val role =
                        roleService.findById(
                            id =
                                roleId,

                            companyId =
                                user.companyId,
                        )

                    call.respond(
                        HttpStatusCode.OK,
                        role.toResponse(),
                    )
                }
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