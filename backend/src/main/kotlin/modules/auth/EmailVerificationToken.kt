package com.modules.auth

import java.time.Instant
import java.util.UUID

data class EmailVerificationToken(
    val id: UUID,
    val employeeId: UUID,
    val tokenHash: String,
    val expiresAt: Instant,
    val usedAt: Instant?,
    val createdAt: Instant,
)