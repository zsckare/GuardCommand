package com.modules.company

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.companyAdministratorRoutes(
    service: CompanyAdministratorService,
    authorizationService: AuthorizationService,
) {

    authenticate("auth-jwt") {

        route(
            "/api/v1/companies/{companyId}/administrators"
        ) {

            get {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "platform.company.view",
                    )

                val companyId =
                    call.parameters["companyId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid company ID."
                        )

                call.respond(
                    service.list(companyId)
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
                            "platform.company.update",
                    )

                val companyId =
                    call.parameters["companyId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid company ID."
                        )

                val request =
                    call.receive<CreateCompanyAdministratorRequest>()

                val response =
                    service.create(
                        companyId = companyId,
                        request = request,
                    )

                call.respond(
                    HttpStatusCode.Created,
                    response,
                )
            }

            delete("/{employeeId}") {
                val user =
                    call.authenticatedUser()

                authorizationService
                    .requirePermission(
                        employeeId =
                            user.employeeId,
                        permission =
                            "platform.company.update",
                    )

                val companyId =
                    call.parameters["companyId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid company ID."
                        )

                val employeeId =
                    call.parameters["employeeId"]
                        ?.toUUID()
                        ?: throw ValidationException(
                            message =
                                "Invalid employee ID."
                        )

                service.remove(
                    companyId = companyId,
                    employeeId = employeeId,
                )

                call.respond(
                    HttpStatusCode.NoContent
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