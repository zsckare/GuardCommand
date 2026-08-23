package com.modules.auth

import java.util.UUID
import java.time.Instant

data class AuthSession(
    val id: UUID,
    val employeeId: UUID,
    val createdAt: Instant,
    val expiresAt: Instant,
    val lastUsedAt: Instant,
    val revokedAt: Instant?,
    val ipAddress: String?,
    val userAgent: String?,
)

data class RefreshToken(
    val id: UUID,
    val sessionId: UUID,
    val tokenHash: String,
    val expiresAt: Instant,
    val usedAt: Instant?,
    val revokedAt: Instant?,
    val createdAt: Instant,
)