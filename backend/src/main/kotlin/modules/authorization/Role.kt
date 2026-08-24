package com.modules.authorization

import java.time.Instant
import java.util.UUID

enum class RoleStatus {
    ACTIVE,
    INACTIVE
}

data class Role(
    val id: UUID,
    val companyId: UUID?,
    val name: String,
    val scope: RoleScope,
    val description: String?,
    val status: RoleStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class RoleScope {
    PLATFORM,
    TENANT
}