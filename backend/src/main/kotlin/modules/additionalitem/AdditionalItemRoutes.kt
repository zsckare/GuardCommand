package com.modules.additionalitem

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

fun Route.additionalItemRoutes(
    service: AdditionalItemService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/additional-items") {
            get {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "additionalitem.view")
                call.respond(HttpStatusCode.OK, service.findAll(user.companyId).map { it.toResponse() })
            }

            post {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "additionalitem.create")
                val item = service.create(user.companyId, call.receive<CreateAdditionalItemRequest>())
                call.respond(HttpStatusCode.Created, item.toResponse())
            }

            get("/{itemId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "additionalitem.view")
                val id = call.parameters["itemId"].toUUIDOrThrow()
                call.respond(HttpStatusCode.OK, service.findById(user.companyId, id).toResponse())
            }

            patch("/{itemId}") {
                val user = call.authenticatedUser()
                authorizationService.requirePermission(user.employeeId, "additionalitem.update")
                val id = call.parameters["itemId"].toUUIDOrThrow()
                val item = service.update(user.companyId, id, call.receive<UpdateAdditionalItemRequest>())
                call.respond(HttpStatusCode.OK, item.toResponse())
            }
        }
    }
}

private fun String?.toUUIDOrThrow(): UUID =
    try {
        UUID.fromString(this ?: "")
    } catch (_: IllegalArgumentException) {
        throw ValidationException(
            message = "Invalid Additional Item ID.",
            details = mapOf("itemId" to "invalid_format"),
        )
    }
