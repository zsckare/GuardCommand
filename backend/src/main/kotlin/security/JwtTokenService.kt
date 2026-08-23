package com.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import java.time.Instant
import java.util.Date
import java.util.UUID

class JwtTokenService(
    secret: String,
    private val issuer: String,
    private val audience: String,
    private val accessTokenMinutes: Long,
) : TokenService {

    private val algorithm =
        Algorithm.HMAC256(secret)

    override val accessTokenExpiresInSeconds: Long
        get() = accessTokenMinutes * 60

    override fun createAccessToken(
        employeeId: UUID,
        companyId: UUID,
        sessionId: UUID,
    ): String {

        val now = Instant.now()

        val expiresAt =
            now.plusSeconds(
                accessTokenExpiresInSeconds
            )

        return JWT.create()
            .withIssuer(issuer)
            .withAudience(audience)
            .withSubject(employeeId.toString())
            .withClaim(
                "companyId",
                companyId.toString()
            )
            .withClaim(
                "sessionId",
                sessionId.toString()
            )
            .withIssuedAt(
                Date.from(now)
            )
            .withExpiresAt(
                Date.from(expiresAt)
            )
            .sign(algorithm)
    }
}