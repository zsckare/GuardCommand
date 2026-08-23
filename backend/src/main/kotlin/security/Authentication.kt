package com.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.modules.auth.SessionRepository
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import java.util.UUID

fun Application.configureAuthentication() {

    val sessionRepository = SessionRepository()

    val jwtConfig =
        environment.config.config("auth.jwt")

    val secret =
        jwtConfig.property("secret").getString()

    val issuer =
        jwtConfig.property("issuer").getString()

    val audience =
        jwtConfig.property("audience").getString()

    val realm =
        jwtConfig.property("realm").getString()

    val verifier =
        JWT
            .require(
                Algorithm.HMAC256(secret)
            )
            .withIssuer(issuer)
            .withAudience(audience)
            .build()

    install(Authentication) {

        jwt("auth-jwt") {

            this.realm = realm

            verifier(verifier)

            validate { credential ->

                val employeeId =
                    credential.payload.subject

                val companyId =
                    credential.payload
                        .getClaim("companyId")
                        .asString()

                val sessionIdRaw =
                    credential.payload
                        .getClaim("sessionId")
                        .asString()

                if (
                    employeeId.isNullOrBlank() ||
                    companyId.isNullOrBlank() ||
                    sessionIdRaw.isNullOrBlank()
                ) {
                    return@validate null
                }

                val sessionId =
                    try {
                        UUID.fromString(sessionIdRaw)
                    } catch (_: IllegalArgumentException) {
                        return@validate null
                    }

                if (
                    !sessionRepository.isActive(
                        sessionId
                    )
                ) {
                    return@validate null
                }

                JWTPrincipal(
                    credential.payload
                )
            }

            challenge { _, _ ->

                call.respond(
                    HttpStatusCode.Unauthorized,
                    mapOf(
                        "error" to "Unauthorized"
                    )
                )
            }
        }
    }
}