package com.modules.billing.invoice

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * One Location/Site block inside an invoice.
 *
 * GuardCommand models Location and Site independently. A Location may contain
 * multiple Sites, so the Site snapshot is required for SINGLE_SITE invoices and
 * for correctly separating Sites inside a COMBINED invoice.
 *
 * PO Number, Sales Tax Rate and Location/Site identity are snapshots. Editing
 * Location or Site later must never rewrite historical invoices.
 */
data class InvoiceLocation(
    val id: UUID,
    val companyId: UUID,
    val invoiceId: UUID,

    val locationId: UUID,
    val locationName: String,

    /**
     * Site is nullable because Shifts currently allow site_id = NULL.
     *
     * Normal Billing generation should use a Site whenever the Shift has one.
     * The nullable form preserves compatibility with legacy/location-only data.
     */
    val siteId: UUID?,
    val siteName: String?,

    val locationAddressLine1: String?,
    val locationAddressLine2: String?,
    val locationCity: String?,
    val locationState: String?,
    val locationPostalCode: String?,
    val locationCountry: String?,

    val purchaseOrderNumber: String?,
    val salesTaxRate: BigDecimal,

    val subtotal: BigDecimal,
    val salesTaxAmount: BigDecimal,
    val total: BigDecimal,

    val sortOrder: Int,

    val createdAt: Instant,
    val updatedAt: Instant,
)
