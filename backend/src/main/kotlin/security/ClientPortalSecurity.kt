package com.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import java.time.Instant
import java.util.Date
import java.util.UUID

data class AuthenticatedClientPortalUser(
    val portalUserId: UUID,
    val companyId: UUID,
    val clientId: UUID,
    val sessionId: UUID,
)

fun ApplicationCall.authenticatedClientPortalUser(): AuthenticatedClientPortalUser {
    val principal =
        principal<JWTPrincipal>()
            ?: throw IllegalStateException(
                "Client Portal principal is missing.",
            )

    return AuthenticatedClientPortalUser(
        portalUserId =
            UUID.fromString(
                principal.payload.subject,
            ),
        companyId =
            UUID.fromString(
                principal.payload
                    .getClaim("companyId")
                    .asString(),
            ),
        clientId =
            UUID.fromString(
                principal.payload
                    .getClaim("clientId")
                    .asString(),
            ),
        sessionId =
            UUID.fromString(
                principal.payload
                    .getClaim("sessionId")
                    .asString(),
            ),
    )
}

/**
 * Separate JWT namespace for external Client Portal identities.
 *
 * It intentionally uses a different issuer/audience from employee JWTs even
 * when both are signed by the same installation secret.
 */
class ClientPortalTokenService(
    secret: String,
    private val issuer: String,
    private val audience: String,
    private val accessTokenMinutes: Long,
) {
    private val algorithm =
        Algorithm.HMAC256(secret)

    val expiresInSeconds: Long
        get() =
            accessTokenMinutes * 60

    fun createAccessToken(
        portalUserId: UUID,
        companyId: UUID,
        clientId: UUID,
        sessionId: UUID,
    ): String {
        val now =
            Instant.now()

        val expiresAt =
            now.plusSeconds(
                expiresInSeconds,
            )

        return JWT.create()
            .withIssuer(issuer)
            .withAudience(audience)
            .withSubject(
                portalUserId.toString(),
            )
            .withClaim(
                "companyId",
                companyId.toString(),
            )
            .withClaim(
                "clientId",
                clientId.toString(),
            )
            .withClaim(
                "sessionId",
                sessionId.toString(),
            )
            .withClaim(
                "tokenType",
                "client_portal",
            )
            .withIssuedAt(
                Date.from(now),
            )
            .withExpiresAt(
                Date.from(expiresAt),
            )
            .sign(algorithm)
    }
}
