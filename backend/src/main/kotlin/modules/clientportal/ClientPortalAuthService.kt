package com.modules.clientportal

import com.modules.auth.UnauthorizedException
import com.common.ForbiddenException
import com.security.ClientPortalTokenService
import com.security.PasswordHasher
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class ClientPortalAuthService(
    private val repository: ClientPortalRepository,
    private val passwordHasher: PasswordHasher,
    private val tokenService: ClientPortalTokenService,
) {
    suspend fun login(
        request: ClientPortalLoginRequest,
        ipAddress: String?,
        userAgent: String?,
    ): ClientPortalLoginResponse {
        val tenantCode =
            request.tenantCode
                .trim()
                .uppercase()

        val email =
            request.email
                .trim()
                .lowercase()

        if (
            tenantCode.isBlank() ||
            email.isBlank() ||
            request.password.isBlank()
        ) {
            throw invalidCredentials()
        }

        val user =
            repository.findLogin(
                tenantCode,
                email,
            ) ?: throw invalidCredentials()

        if (
            user.status != "ACTIVE" ||
            user.clientStatus != "ACTIVE"
        ) {
            throw UnauthorizedException(
                code =
                    "CLIENT_PORTAL_ACCESS_DISABLED",
                message =
                    "Client Portal access is disabled.",
            )
        }

        if (
            !passwordHasher.verify(
                request.password,
                user.passwordHash,
            )
        ) {
            throw invalidCredentials()
        }

        val expiresAt =
            OffsetDateTime.now(
                ZoneOffset.UTC,
            ).plusSeconds(
                tokenService
                    .expiresInSeconds,
            )

        val sessionId =
            repository.createSession(
                userId =
                    user.id,
                expiresAt =
                    expiresAt,
                ipAddress =
                    ipAddress,
                userAgent =
                    userAgent,
            )

        repository.markLogin(
            user.id,
        )

        return ClientPortalLoginResponse(
            accessToken =
                tokenService
                    .createAccessToken(
                        portalUserId =
                            user.id,
                        companyId =
                            user.companyId,
                        clientId =
                            user.clientId,
                        sessionId =
                            sessionId,
                    ),
            expiresIn =
                tokenService
                    .expiresInSeconds,
        )
    }

    suspend fun me(
        portalUserId: UUID,
    ): ClientPortalMeResponse {
        val user =
            repository.findUser(
                portalUserId,
            ) ?: throw UnauthorizedException(
                code =
                    "CLIENT_PORTAL_UNAUTHORIZED",
                message =
                    "Client Portal session is no longer valid.",
            )

        if (
            user.status != "ACTIVE" ||
            user.clientStatus != "ACTIVE"
        ) {
            throw UnauthorizedException(
                code =
                    "CLIENT_PORTAL_ACCESS_DISABLED",
                message =
                    "Client Portal access is disabled.",
            )
        }

        return user.toMe()
    }

    suspend fun logout(
        sessionId: UUID,
    ) {
        repository.revokeSession(
            sessionId,
        )
    }

    suspend fun requirePermission(
        portalUserId: UUID,
        permission: String,
    ): ClientPortalAuthRecord {
        val user =
            repository.findUser(
                portalUserId,
            ) ?: throw UnauthorizedException(
                code =
                    "CLIENT_PORTAL_UNAUTHORIZED",
                message =
                    "Client Portal session is no longer valid.",
            )

        if (
            user.status != "ACTIVE" ||
            user.clientStatus != "ACTIVE"
        ) {
            throw UnauthorizedException(
                code =
                    "CLIENT_PORTAL_ACCESS_DISABLED",
                message =
                    "Client Portal access is disabled.",
            )
        }

        if (
            permission !in
            user.permissions
        ) {
            throw ForbiddenException(
                code =
                    "CLIENT_PORTAL_PERMISSION_DENIED",
                message =
                    "Your Client Portal account does not have access to this feature.",
            )
        }

        return user
    }

    private fun ClientPortalAuthRecord.toMe() =
        ClientPortalMeResponse(
            id = id.toString(),
            companyId =
                companyId.toString(),
            clientId =
                clientId.toString(),
            name = name,
            email = email,
            clientName =
                clientName,
            permissions =
                permissions,
        )

    private fun invalidCredentials() =
        UnauthorizedException(
            code =
                "INVALID_CLIENT_PORTAL_CREDENTIALS",
            message =
                "Invalid Client Portal credentials.",
        )
}
