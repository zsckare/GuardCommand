package com.modules.patrols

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

/** Admin API for reusable Client Patrol Templates. */
fun Route.clientPatrolRoutes(
    service: ClientPatrolService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/clients/{clientId}/patrol-templates") {
            get {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "client.view",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.findAll(
                        companyId = user.companyId,
                        clientId = call.requirePatrolUuid("clientId"),
                    ),
                )
            }

            post {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "client.update",
                )

                call.respond(
                    HttpStatusCode.Created,
                    service.create(
                        companyId = user.companyId,
                        clientId = call.requirePatrolUuid("clientId"),
                        employeeId = user.employeeId,
                        request = call.receive<CreateClientPatrolTemplateRequest>(),
                    ),
                )
            }

            put("/{templateId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "client.update",
                )

                call.respond(
                    HttpStatusCode.OK,
                    service.update(
                        companyId = user.companyId,
                        clientId = call.requirePatrolUuid("clientId"),
                        templateId = call.requirePatrolUuid("templateId"),
                        employeeId = user.employeeId,
                        request = call.receive<UpdateClientPatrolTemplateRequest>(),
                    ),
                )
            }
        }
    }
}

private fun io.ktor.server.application.ApplicationCall
        .requirePatrolUuid(name: String): UUID {
    val raw = parameters[name]
        ?: throw ValidationException(
            message = "Missing $name.",
        )

    return try {
        UUID.fromString(raw)
    } catch (_: IllegalArgumentException) {
        throw ValidationException(
            message = "Invalid $name.",
        )
    }
}
