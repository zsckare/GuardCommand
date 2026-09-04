package com.modules.contract

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * Snapshot of an Additional Item configured for one Location in a Contract Version.
 *
 * Additional Items belong to a Location, not directly to a Site. All Sites under
 * that Location inherit the configured items during invoice generation.
 *
 * locationId/locationName are nullable only for compatibility with contract
 * versions created before V97. Every new write requires a valid Location.
 */
data class ContractAdditionalItem(
    val id: UUID,
    val companyId: UUID,
    val contractVersionId: UUID,

    val locationId: UUID?,
    val locationName: String?,

    val additionalItemId: UUID,
    val itemName: String,
    val itemDescription: String?,

    val quantity: Int,
    val unitPrice: BigDecimal,

    val createdAt: Instant,
    val updatedAt: Instant,
)
