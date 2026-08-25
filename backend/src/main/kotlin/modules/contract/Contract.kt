package com.modules.contract

import java.time.Instant
import java.util.UUID

data class Contract(
    val id: UUID,
    val companyId: UUID,
    val clientId: UUID,

    val contractNumber: String,
    val name: String,

    val createdAt: Instant,
    val updatedAt: Instant,
)