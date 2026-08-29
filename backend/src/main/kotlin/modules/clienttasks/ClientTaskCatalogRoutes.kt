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

fun Route.clientTaskCatalogRoutes(
    service:
    ClientTaskCatalogService,
    authorizationService:
    AuthorizationService,
) {
    authenticate("auth-jwt") {
        route(
            "/api/v1/clients/{clientId}/task-catalog"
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
                            call.requireCatalogUuid(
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
                            call.requireCatalogUuid(
                                "clientId"
                            ),
                        employeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    CreateClientTaskCatalogRequest
                                    >(),
                    ),
                )
            }

            put("/{taskId}") {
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
                            call.requireCatalogUuid(
                                "clientId"
                            ),
                        taskId =
                            call.requireCatalogUuid(
                                "taskId"
                            ),
                        employeeId =
                            user.employeeId,
                        request =
                            call.receive<
                                    UpdateClientTaskCatalogRequest
                                    >(),
                    ),
                )
            }
        }
    }
}

private fun io.ktor.server.application.ApplicationCall
        .requireCatalogUuid(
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
