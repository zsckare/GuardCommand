package com.modules.billing.invoice

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * One batch execution of invoice generation.
 */
data class InvoiceRun(
    val id: UUID,
    val companyId: UUID,
    val periodFrom: LocalDate,
    val periodTo: LocalDate,
    val status: InvoiceRunStatus,
    val generatedInvoiceCount: Int,
    val subtotal: BigDecimal,
    val salesTaxTotal: BigDecimal,
    val total: BigDecimal,
    val failureMessage: String? = null,
    val createdByEmployeeId: UUID,
    val createdAt: Instant,
    val updatedAt: Instant,
)
