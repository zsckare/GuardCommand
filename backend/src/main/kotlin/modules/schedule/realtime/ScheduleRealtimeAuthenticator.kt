package com.modules.schedule.realtime

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.modules.auth.SessionRepository
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeStatus
import com.security.AuthenticatedUser
import java.util.UUID

class ScheduleRealtimeAuthenticator(
    secret: String,
    issuer: String,
    audience: String,
    private val sessionRepository:
    SessionRepository,
    private val employeeRepository:
    EmployeeRepository,
) {
    private val verifier:
            JWTVerifier =
        JWT
            .require(
                Algorithm.HMAC256(
                    secret,
                ),
            )
            .withIssuer(
                issuer,
            )
            .withAudience(
                audience,
            )
            .build()

    suspend fun authenticate(
        accessToken: String,
    ): AuthenticatedUser? {
        val jwt =
            try {
                verifier.verify(
                    accessToken,
                )
            } catch (
                _: Throwable,
            ) {
                return null
            }

        val employeeId =
            jwt.subject
                ?.toUUIDOrNull()
                ?: return null

        val companyId =
            jwt
                .getClaim(
                    "companyId",
                )
                .asString()
                ?.toUUIDOrNull()
                ?: return null

        val sessionId =
            jwt
                .getClaim(
                    "sessionId",
                )
                .asString()
                ?.toUUIDOrNull()
                ?: return null

        val session =
            sessionRepository
                .findById(
                    sessionId,
                )
                ?: return null

        if (
            session.employeeId !=
            employeeId
        ) {
            return null
        }

        if (
            !sessionRepository
                .isActive(
                    sessionId,
                )
        ) {
            return null
        }

        val employee =
            employeeRepository
                .findById(
                    employeeId,
                )
                ?: return null

        if (
            employee.companyId !=
            companyId
        ) {
            return null
        }

        if (
            employee.status !=
            EmployeeStatus.ACTIVE
        ) {
            return null
        }

        if (
            employee.accessStatus !=
            EmployeeAccessStatus.ACTIVE
        ) {
            return null
        }

        return AuthenticatedUser(
            employeeId = employeeId,
            companyId = companyId,
            sessionId = sessionId,
        )
    }
}

private fun String.toUUIDOrNull():
        UUID? =
    try {
        UUID.fromString(
            this,
        )
    } catch (
        _: IllegalArgumentException,
    ) {
        null
    }
