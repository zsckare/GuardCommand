package com.modules.additionalitem

import java.time.Instant
import java.util.UUID

data class AdditionalItem(
    val id: UUID,
    val companyId: UUID,
    val name: String,
    val description: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
