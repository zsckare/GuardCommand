package com.security

import java.util.UUID

interface TokenService {

    fun createAccessToken(
        employeeId: UUID,
        companyId: UUID,
        sessionId: UUID,
    ): String

    val accessTokenExpiresInSeconds: Long
}