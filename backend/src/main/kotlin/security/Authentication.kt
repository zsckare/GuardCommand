package com.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.modules.auth.SessionRepository
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeStatus
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import java.util.UUID

fun Application.configureAuthentication() {

    val sessionRepository =
        SessionRepository()

    val employeeRepository =
        EmployeeRepository()

    val jwtConfig =
        environment.config
            .config(
                "auth.jwt"
            )

    val secret =
        jwtConfig
            .property(
                "secret"
            )
            .getString()

    val issuer =
        jwtConfig
            .property(
                "issuer"
            )
            .getString()

    val audience =
        jwtConfig
            .property(
                "audience"
            )
            .getString()

    val realm =
        jwtConfig
            .property(
                "realm"
            )
            .getString()

    val verifier =
        JWT
            .require(
                Algorithm.HMAC256(
                    secret
                )
            )
            .withIssuer(
                issuer
            )
            .withAudience(
                audience
            )
            .build()

    install(Authentication) {

        jwt("auth-jwt") {

            this.realm =
                realm

            verifier(
                verifier
            )

            validate { credential ->

                /*
                 * Read all identity claims
                 * from the JWT.
                 */
                val employeeIdRaw =
                    credential.payload
                        .subject

                val companyIdRaw =
                    credential.payload
                        .getClaim(
                            "companyId"
                        )
                        .asString()

                val sessionIdRaw =
                    credential.payload
                        .getClaim(
                            "sessionId"
                        )
                        .asString()

                if (
                    employeeIdRaw
                        .isNullOrBlank() ||
                    companyIdRaw
                        .isNullOrBlank() ||
                    sessionIdRaw
                        .isNullOrBlank()
                ) {
                    return@validate null
                }

                /*
                 * Never trust UUID claims
                 * until they have been parsed.
                 */
                val employeeId =
                    try {
                        UUID.fromString(
                            employeeIdRaw
                        )
                    } catch (
                        _: IllegalArgumentException
                    ) {
                        return@validate null
                    }

                val companyId =
                    try {
                        UUID.fromString(
                            companyIdRaw
                        )
                    } catch (
                        _: IllegalArgumentException
                    ) {
                        return@validate null
                    }

                val sessionId =
                    try {
                        UUID.fromString(
                            sessionIdRaw
                        )
                    } catch (
                        _: IllegalArgumentException
                    ) {
                        return@validate null
                    }

                /*
                 * Load the Session instead of
                 * checking only its existence.
                 *
                 * This allows us to verify that
                 * the JWT employee actually owns
                 * the Session.
                 */
                val session =
                    sessionRepository
                        .findById(
                            sessionId
                        )
                        ?: return@validate null

                /*
                 * Session must belong to the
                 * Employee declared by the JWT.
                 */
                if (
                    session.employeeId !=
                    employeeId
                ) {
                    return@validate null
                }

                /*
                 * Session must still be active.
                 *
                 * This immediately invalidates
                 * access tokens after logout or
                 * Session revocation.
                 */
                if (
                    !sessionRepository
                        .isActive(
                            sessionId
                        )
                ) {
                    return@validate null
                }

                /*
                 * Load the Employee from the DB.
                 *
                 * Authentication state must not
                 * rely exclusively on JWT claims.
                 */
                val employee =
                    employeeRepository
                        .findById(
                            employeeId
                        )
                        ?: return@validate null

                /*
                 * Prevent cross-company identity
                 * inconsistencies.
                 */
                if (
                    employee.companyId !=
                    companyId
                ) {
                    return@validate null
                }

                /*
                 * Employment status must remain
                 * ACTIVE.
                 */
                if (
                    employee.status !=
                    EmployeeStatus.ACTIVE
                ) {
                    return@validate null
                }

                /*
                 * Authentication access must
                 * remain ACTIVE.
                 *
                 * PENDING and DISABLED employees
                 * cannot use an existing JWT.
                 */
                if (
                    employee.accessStatus !=
                    EmployeeAccessStatus.ACTIVE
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
                        "error" to
                                "Unauthorized"
                    ),
                )
            }
        }
    }
}