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
    emailVerificationService:
    EmailVerificationService,
) {


    route("/api/v1/auth") {
        post("/dev/email-verification/{employeeId}") {
            val employeeIdRaw =
                call.parameters["employeeId"]
                    ?: throw ValidationException(
                        message = "Employee ID is required."
                    )

            val employeeId =
                try {
                    UUID.fromString(employeeIdRaw)
                } catch (_: IllegalArgumentException) {
                    throw ValidationException(
                        message = "Invalid employee ID."
                    )
                }

            val token =
                emailVerificationService.generate(
                    employeeId
                )

            call.respond(
                HttpStatusCode.Created,
                DevelopmentVerificationTokenResponse(
                    token = token
                )
            )
        }

        post("/verify-email") {

            val request =
                call.receive<VerifyEmailRequest>()

            emailVerificationService.verify(
                request
            )

            call.respond(
                HttpStatusCode.OK,
                EmailVerificationResponse(
                    message =
                        "Email verified successfully."
                )
            )
        }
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