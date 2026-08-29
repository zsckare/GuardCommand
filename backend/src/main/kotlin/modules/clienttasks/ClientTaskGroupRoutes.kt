package com.modules.clienttasks

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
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

fun Route.clientTaskGroupRoutes(
    service:
    ClientTaskGroupService,
    authorizationService:
    AuthorizationService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/clients/{clientId}/task-groups"
        ) {
            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "client.view",
                    )

                call.respond(
                    HttpStatusCode.OK,
                    service.findAll(
                        companyId =
                            user.companyId,
                        clientId =
                            call.requireGroupUuid(
                                "clientId"
                            ),
                    ),
                )
            }

            post {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "client.update",
                    )

                call.respond(
                    HttpStatusCode.Created,
                    service.create(
                        companyId =
                            user.companyId,
                        clientId =
                            call.requireGroupUuid(
                                "clientId"
                            ),
                        employeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    CreateClientTaskGroupRequest
                                    >(),
                    ),
                )
            }

            put("/{groupId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "client.update",
                    )

                call.respond(
                    HttpStatusCode.OK,
                    service.update(
                        companyId =
                            user.companyId,
                        clientId =
                            call.requireGroupUuid(
                                "clientId"
                            ),
                        groupId =
                            call.requireGroupUuid(
                                "groupId"
                            ),
                        employeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    UpdateClientTaskGroupRequest
                                    >(),
                    ),
                )
            }
        }
    }
}

private fun io.ktor.server.application.ApplicationCall
        .requireGroupUuid(
    name: String,
): UUID {
    val raw =
        parameters[name]
            ?: throw ValidationException(
                message =
                    "Missing $name.",
            )

    return try {
        UUID.fromString(
            raw
        )
    } catch (
        _: IllegalArgumentException
    ) {
        throw ValidationException(
            message =
                "Invalid $name.",
        )
    }
}
