package com.modules.branch

import java.time.Instant
import java.util.UUID

data class Branch(
    val id: UUID,
    val companyId: UUID,

    val code: String,
    val name: String,

    val createdAt: Instant,
    val updatedAt: Instant,
)