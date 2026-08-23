package com.modules.auth

import com.common.ValidationException
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.UUID

fun Route.credentialsRoutes(
    service: CredentialsService,
) {

    post("/api/v1/employees/{employeeId}/credentials") {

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
            call.receive<SetPasswordRequest>()

        service.createCredentials(
            employeeId = employeeId,
            request = request,
        )

        call.respond(
            HttpStatusCode.Created,
            MessageResponse(
                message = "Credentials created successfully."
            )
        )
    }
}
fun Route.authRoutes(
    service: AuthService,
) {

    route("/api/v1/auth") {

        post("/login") {
            val request =
                call.receive<LoginRequest>()

            val response =
                service.login(request)

            call.respond(
                HttpStatusCode.OK,
                response,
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