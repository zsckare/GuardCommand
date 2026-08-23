package com.modules.employee

import com.common.ValidationException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.employeeRoutes(
    service: EmployeeService,
) {
    route("/api/v1/employees") {

        post {
            val request = call.receive<CreateEmployeeRequest>()

            val employee = service.create(request)

            call.respond(
                HttpStatusCode.Created,
                employee.toResponse()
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

            val employees =
                service.findAllByCompany(companyId)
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