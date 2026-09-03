package com.modules.contract

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ContractAdditionalItem(
    val id: UUID,
    val companyId: UUID,
    val contractVersionId: UUID,
    val additionalItemId: UUID,
    val itemName: String,
    val itemDescription: String?,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val createdAt: Instant,
    val updatedAt: Instant,
)
