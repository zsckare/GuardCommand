package com.modules.client

import java.time.Instant
import java.util.UUID

data class Client(
    val id: UUID,
    val companyId: UUID,

    val branchId: UUID?,

    val code: String,
    val name: String,
    val status: ClientStatus,

    val contactName: String?,
    val contactEmail: String?,
    val contactPhone: String?,

    val billingEmail: String?,

    val address: String?,
    val aptSuite: String?,

    val createdAt: Instant,
    val updatedAt: Instant,
)