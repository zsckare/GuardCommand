package com.security

import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import java.util.UUID

data class AuthenticatedUser(
    val employeeId: UUID,
    val companyId: UUID,
    val sessionId: UUID,
)

fun ApplicationCall.authenticatedUser(): AuthenticatedUser {

    val principal =
        principal<JWTPrincipal>()
            ?: throw IllegalStateException(
                "Authenticated principal is missing."
            )

    val employeeId =
        UUID.fromString(
            principal.payload.subject
        )

    val companyId =
        UUID.fromString(
            principal.payload
                .getClaim("companyId")
                .asString()
        )

    val sessionId =
        UUID.fromString(
            principal.payload
                .getClaim("sessionId")
                .asString()
        )

    return AuthenticatedUser(
        employeeId = employeeId,
        companyId = companyId,
        sessionId = sessionId,
    )
}