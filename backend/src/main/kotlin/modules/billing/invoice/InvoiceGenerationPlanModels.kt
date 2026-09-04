package com.modules.billing.invoice

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * In-memory financial plan created before any invoice persistence occurs.
 *
 * These models make it possible to validate the complete generation batch
 * before the writer starts its database transaction.
 */
data class PlannedInvoice(
    val id: UUID,
    val companyId: UUID,
    val invoiceRunId: UUID,

    val clientId: UUID,
    val contractId: UUID,
    val contractVersionId: UUID,

    val periodFrom: LocalDate,
    val periodTo: LocalDate,
    val invoiceDate: LocalDate,
    val dueDate: LocalDate?,

    val billingName: String,
    val billingAddressLine1: String?,
    val billingAddressLine2: String?,
    val billingCity: String?,
    val billingState: String?,
    val billingPostalCode: String?,
    val billingCountry: String?,

    // Seller snapshot from Company Billing Settings.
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

    val locations: List<PlannedInvoiceLocation>,
) {
    val subtotal: BigDecimal
        get() = locations.sumOf { it.subtotal }

    val salesTaxTotal: BigDecimal
        get() = locations.sumOf { it.salesTaxAmount }

    val total: BigDecimal
        get() = locations.sumOf { it.total }

    val consumedPeriodIds: List<UUID>
        get() =
            locations
                .flatMap { it.shifts }
                .flatMap { it.periodIds }
                .distinct()
}

data class PlannedInvoiceLocation(
    val id: UUID,

    val locationId: UUID,
    val locationName: String,

    val siteId: UUID?,
    val siteName: String?,

    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,

    val purchaseOrderNumber: String?,
    val salesTaxRate: BigDecimal,

    val shifts: List<PlannedInvoiceShift>,
    val additionalItems: List<PlannedInvoiceAdditionalItem>,

    val sortOrder: Int,
) {
    val subtotal: BigDecimal
        get() =
            shifts.sumOf { it.subtotal }
                .add(
                    additionalItems.sumOf {
                        it.amount
                    }
                )
                .money()

    val salesTaxAmount: BigDecimal
        get() =
            subtotal
                .multiply(salesTaxRate)
                .divide(BigDecimal("100"))
                .money()

    val total: BigDecimal
        get() =
            subtotal
                .add(salesTaxAmount)
                .money()
}

data class PlannedInvoiceShift(
    val id: UUID,

    val shiftId: UUID,
    val employeeId: UUID?,
    val employeeName: String?,

    val shiftDate: LocalDate,
    val shiftStartUtc: Instant,
    val shiftEndUtc: Instant,

    val regularHours: BigDecimal,
    val overtimeHours: BigDecimal,
    val doubleTimeHours: BigDecimal,
    val holidayHours: BigDecimal,

    val baseBillRate: BigDecimal,
    val overtimeMultiplier: BigDecimal,
    val doubleTimeMultiplier: BigDecimal,

    /**
     * Holiday is currently an overlay classification in Shift Hours.
     *
     * V1 persists the holiday hours snapshot but does not create an additional
     * holiday premium line until Contract defines an explicit numeric holiday
     * multiplier. Underlying REGULAR/OT/DBL hours are still billed normally.
     */
    val holidayMultiplier: BigDecimal = BigDecimal.ONE,

    val lines: List<PlannedInvoiceLine>,
    val periodIds: List<UUID>,
) {
    val subtotal: BigDecimal
        get() =
            lines
                .sumOf { it.amount }
                .money()
}

data class PlannedInvoiceAdditionalItem(
    val id: UUID,
    val contractAdditionalItemId: UUID,
    val description: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
) {
    val amount: BigDecimal
        get() =
            quantity
                .multiply(unitPrice)
                .money()
}

data class PlannedInvoiceLine(
    val id: UUID,
    val type: InvoiceLineType,
    val description: String,
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    val amount: BigDecimal,
    val sourceType: InvoiceLineSourceType? = null,
    val sourceId: UUID? = null,
    val sortOrder: Int,
)

data class InvoiceGenerationResult(
    val invoiceRunId: UUID,
    val generatedInvoiceIds: List<UUID>,
    val generatedInvoiceCount: Int,
    val subtotal: BigDecimal,
    val salesTaxTotal: BigDecimal,
    val total: BigDecimal,
)

internal fun BigDecimal.money(): BigDecimal =
    setScale(2, java.math.RoundingMode.HALF_UP)
