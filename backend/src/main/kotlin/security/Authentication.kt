package com.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.modules.auth.SessionRepository
import com.modules.authorization.EmployeeRoleRepository
import com.modules.authorization.SystemRoleService
import com.modules.company.CompanyRepository
import com.modules.company.CompanyStatus
import com.modules.clientportal.ClientPortalRepository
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

    val clientPortalRepository =
        ClientPortalRepository()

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

    val clientPortalIssuer =
        "$issuer-client-portal"

    val clientPortalAudience =
        "$audience-client-portal"

    val clientPortalVerifier =
        JWT
            .require(
                Algorithm.HMAC256(
                    secret
                )
            )
            .withIssuer(
                clientPortalIssuer
            )
            .withAudience(
                clientPortalAudience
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
                // A token is valid only for the active tenant stored in its session.
                // El JWT debe coincidir con el tenant activo de la sesión.
                val activeCompanyId = session.activeCompanyId ?: employee.companyId
                if (companyId != activeCompanyId) {
                    return@validate null
                }
                if (activeCompanyId != employee.companyId) {
                    // Recheck the PLATFORM role on every request: revoking the role
                    // immediately revokes cross-tenant access.
                    // Comprobamos el rol global en cada petición.
                    if (!SystemRoleService(EmployeeRoleRepository())
                            .isSuperAdmin(employeeId)
                    ) {
                        return@validate null
                    }
                    if (CompanyRepository().findById(activeCompanyId)?.status != CompanyStatus.ACTIVE) {
                        return@validate null
                    }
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

        jwt("client-portal-jwt") {
            this.realm =
                "$realm-client-portal"

            verifier(
                clientPortalVerifier,
            )

            validate { credential ->
                val portalUserId =
                    credential.payload
                        .subject
                        ?.let {
                            runCatching {
                                UUID.fromString(it)
                            }.getOrNull()
                        }
                        ?: return@validate null

                val companyId =
                    credential.payload
                        .getClaim("companyId")
                        .asString()
                        ?.let {
                            runCatching {
                                UUID.fromString(it)
                            }.getOrNull()
                        }
                        ?: return@validate null

                val clientId =
                    credential.payload
                        .getClaim("clientId")
                        .asString()
                        ?.let {
                            runCatching {
                                UUID.fromString(it)
                            }.getOrNull()
                        }
                        ?: return@validate null

                val sessionId =
                    credential.payload
                        .getClaim("sessionId")
                        .asString()
                        ?.let {
                            runCatching {
                                UUID.fromString(it)
                            }.getOrNull()
                        }
                        ?: return@validate null

                if (
                    credential.payload
                        .getClaim("tokenType")
                        .asString() !=
                    "client_portal"
                ) {
                    return@validate null
                }

                val session =
                    clientPortalRepository
                        .findSession(
                            sessionId,
                        )
                        ?: return@validate null

                if (
                    session.userId !=
                    portalUserId ||
                    session.revokedAt !=
                    null ||
                    !session.expiresAt
                        .isAfter(
                            java.time.OffsetDateTime.now(
                                java.time.ZoneOffset.UTC,
                            ),
                        )
                ) {
                    return@validate null
                }

                val user =
                    clientPortalRepository
                        .findUser(
                            portalUserId,
                        )
                        ?: return@validate null

                if (
                    user.companyId !=
                    companyId ||
                    user.clientId !=
                    clientId ||
                    user.status !=
                    "ACTIVE" ||
                    user.clientStatus !=
                    "ACTIVE"
                ) {
                    return@validate null
                }

                clientPortalRepository
                    .touchSession(
                        sessionId,
                    )

                JWTPrincipal(
                    credential.payload,
                )
            }

            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    mapOf(
                        "error" to
                                "Unauthorized",
                    ),
                )
            }
        }
    }
}