package com.modules.client

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.clientRoutes(
    service: ClientService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/clients") {

            post {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "client.create",
                )

                val request =
                    call.receive<CreateClientRequest>()

                val client =
                    service.create(
                        companyId = user.companyId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    client.toResponse(),
                )
            }

            get {
                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "client.view",
                )

                val clients =
                    service.findAllByCompany(
                        user.companyId
                    )
                        .map {
                            it.toResponse()
                        }

                call.respond(
                    HttpStatusCode.OK,
                    clients,
                )
            }

            get("/{clientId}") {
                val clientId =
                    call.parameters["clientId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid client ID.",
                            details = mapOf(
                                "clientId" to
                                        "invalid_format"
                            ),
                        )

                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "client.view",
                )

                val client =
                    service.findById(
                        companyId = user.companyId,
                        id = clientId,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    client.toResponse(),
                )
            }

            patch("/{clientId}") {
                val clientId =
                    call.parameters["clientId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid client ID.",
                            details = mapOf(
                                "clientId" to
                                        "invalid_format"
                            ),
                        )

                val user =
                    call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "client.update",
                )

                val request =
                    call.receive<UpdateClientRequest>()

                val client =
                    service.update(
                        companyId = user.companyId,
                        id = clientId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.OK,
                    client.toResponse(),
                )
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