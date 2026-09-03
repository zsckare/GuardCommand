package com.modules.billing.invoice

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * Monetary detail line inside an invoice Location.
 */
data class InvoiceLine(
    val id: UUID,
    val companyId: UUID,
    val invoiceLocationId: UUID,
    val invoiceShiftId: UUID?,
    val type: InvoiceLineType,
    val description: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    val amount: BigDecimal,
    val taxable: Boolean,
    val sourceType: InvoiceLineSourceType?,
    val sourceId: UUID?,
    val sortOrder: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
)
