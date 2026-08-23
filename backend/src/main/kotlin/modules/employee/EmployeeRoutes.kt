package com.modules.employee

import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.employeeRoutes(
    service: EmployeeService,
    authorizationService: AuthorizationService
) {
    route("/api/v1/employees") {

        post {
            val user = call.authenticatedUser()

            authorizationService.requirePermission(
                user.employeeId,
                "employee.create",
            )

            val request =
                call.receive<CreateEmployeeRequest>()

            val employee =
                service.create(
                    companyId = user.companyId,
                    request = request,
                )
        }

        get {
            val companyId = call.request
                .queryParameters["companyId"]
                ?.toUUID()
                ?: throw ValidationException(
                    message = "A valid companyId is required.",
                    details = mapOf(
                        "companyId" to "required_or_invalid"
                    )
                )

            val user = call.authenticatedUser()

            authorizationService.requirePermission(
                employeeId = user.employeeId,
                permission = "employee.view",
            )

            val employees =
                service.findAllByCompany(
                    user.companyId
                )
                    .map { it.toResponse() }

            call.respond(employees)
        }

        get("/{employeeId}") {
            val employeeId =
                call.parameters["employeeId"]
                    ?.toUUID()
                    ?: throw ValidationException(
                        message = "Invalid employee ID.",
                        details = mapOf(
                            "employeeId" to "invalid_format"
                        )
                    )
            val user = call.authenticatedUser()
            authorizationService.requirePermission(
                employeeId = user.employeeId,
                permission = "employee.view",
            )
            val employee =
                service.findById(employeeId)

            call.respond(
                employee.toResponse()
            )
        }

        patch("/{employeeId}") {
            val employeeId =
                call.parameters["employeeId"]
                    ?.toUUID()
                    ?: throw ValidationException(
                        message = "Invalid employee ID.",
                        details = mapOf(
                            "employeeId" to "invalid_format"
                        )
                    )

            val request =
                call.receive<UpdateEmployeeRequest>()
            val user = call.authenticatedUser()
            authorizationService.requirePermission(
                employeeId = user.employeeId,
                permission = "employee.create",
            )
            val employee =
                service.update(
                    id = employeeId,
                    request = request,
                )

            call.respond(
                employee.toResponse()
            )
        }
    }
}

private fun String.toUUID(): UUID? =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        null
    }