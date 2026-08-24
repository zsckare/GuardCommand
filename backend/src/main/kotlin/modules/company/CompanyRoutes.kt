package com.modules.company

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.authenticate
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.companyRoutes(
    service: CompanyService,
    authorizationService: AuthorizationService,
) {
    authenticate("auth-jwt") {
        route("/api/v1/companies") {

            post {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "platform.company.create",
                )
                val request =
                    call.receive<CreateCompanyRequest>()

                val company =
                    service.create(request)

                call.respond(
                    HttpStatusCode.Created,
                    company.toResponse()
                )
            }

            get {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "platform.company.view",
                )

                val companies =
                    service.findAll()
                        .map { it.toResponse() }

                call.respond(companies)
            }

            get("/{companyId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "platform.company.view",
                )

                val companyId =
                    call.parameters["companyId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message = "Invalid company ID."
                        )

                val company =
                    service.findById(companyId)

                call.respond(
                    company.toResponse()
                )
            }

            patch("/{companyId}") {
                val user = call.authenticatedUser()

                authorizationService.requirePermission(
                    employeeId = user.employeeId,
                    permission = "platform.company.update",
                )

                val companyId =
                    call.parameters["companyId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message = "Invalid company ID."
                        )

                val request =
                    call.receive<UpdateCompanyRequest>()

                val company =
                    service.update(
                        id = companyId,
                        request = request,
                    )

                call.respond(
                    company.toResponse()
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