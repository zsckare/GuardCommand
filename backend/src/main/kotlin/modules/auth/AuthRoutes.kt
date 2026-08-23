package com.modules.auth

import com.common.ValidationException
import com.security.authenticatedUser
import io.ktor.http.*
import io.ktor.server.auth.authenticate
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
        post("/refresh") {
            val request =
                call.receive<RefreshRequest>()

            val response =
                service.refresh(request)

            call.respond(
                HttpStatusCode.OK,
                response,
            )
        }

        authenticate("auth-jwt") {

            get("/me") {

                val user =
                    call.authenticatedUser()

                val response =
                    service.me(user.employeeId)

                call.respond(
                    HttpStatusCode.OK,
                    response,
                )
            }

            post("/logout") {
                val user =
                    call.authenticatedUser()

                service.logout(user.sessionId)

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