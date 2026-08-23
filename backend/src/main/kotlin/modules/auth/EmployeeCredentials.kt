package com.modules.auth

import java.time.Instant
import java.util.UUID

data class EmployeeCredentials(
    val employeeId: UUID,
    val passwordHash: String,
    val emailVerifiedAt: Instant?,
    val passwordChangedAt: Instant,
    val failedLoginAttempts: Int,
    val lockedUntil: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
)