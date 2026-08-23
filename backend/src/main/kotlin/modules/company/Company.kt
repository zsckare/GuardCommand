package com.modules.company

import java.time.Instant
import java.util.UUID

data class Company(
    val id: UUID,
    val name: String,
    val slug: String,
    val status: CompanyStatus,
    val tenantCode: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class CompanyStatus {
    ACTIVE,
    INACTIVE,
}