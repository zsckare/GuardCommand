package com.modules.billing.invoice

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Invoice document header.
 *
 * Billing identity/address fields are snapshots. Historical invoices therefore
 * remain unchanged if Client or Contract data is edited later.
 */
data class Invoice(
    val id: UUID,
    val companyId: UUID,
    val invoiceRunId: UUID,
    val clientId: UUID,
    val contractId: UUID,
    val contractVersionId: UUID,
    val invoiceNumber: String?,
    val periodFrom: LocalDate,
    val periodTo: LocalDate,
    val invoiceDate: LocalDate,
    val dueDate: LocalDate?,
    val status: InvoiceStatus,
    val billingName: String,
    val billingAddressLine1: String?,
    val billingAddressLine2: String?,
    val billingCity: String?,
    val billingState: String?,
    val billingPostalCode: String?,
    val billingCountry: String?,
    val sellerName: String?,
    val sellerAddressLine1: String?,
    val sellerAddressLine2: String?,
    val sellerCity: String?,
    val sellerState: String?,
    val sellerPostalCode: String?,
    val sellerCountry: String?,
    val sellerPhone: String?,
    val sellerBillingEmail: String?,
    val sellerLogoStorageKey: String?,
    val sellerLogoFileName: String?,
    val sellerLogoMimeType: String?,
    val invoiceFooter: String?,
    val paymentInstructions: String?,
    val notes: String?,
    val subtotal: BigDecimal,
    val salesTaxTotal: BigDecimal,
    val total: BigDecimal,
    val createdByEmployeeId: UUID,
    val finalizedByEmployeeId: UUID?,
    val finalizedAt: Instant?,
    val voidedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
