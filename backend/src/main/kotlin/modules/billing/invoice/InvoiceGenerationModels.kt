package com.modules.billing.invoice

import com.modules.contract.InvoiceGenerationFrequency
import com.modules.contract.InvoiceGenerationMode
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Read-side models used by Invoice Generation.
 *
 * These classes intentionally represent source data before an Invoice is
 * persisted. They are not API DTOs and are not historical invoice snapshots.
 */

/**
 * Client + active Contract Version eligible for one billing generation run.
 */
data class InvoiceGenerationClient(
    val clientId: UUID,
    val clientCode: String,
    val clientName: String,

    val contractId: UUID,
    val contractNumber: String,
    val contractName: String,

    val contractVersionId: UUID,
    val contractVersion: Int,

    val invoiceGenerationFrequency: InvoiceGenerationFrequency,
    val invoiceGenerationMode: InvoiceGenerationMode,

    val overtimeMultiplier: BigDecimal,
    val doubleTimeMultiplier: BigDecimal,

    val effectiveDate: LocalDate?,
)

/**
 * Location/Site identity used to group billable Shifts.
 *
 * Billing commercial values come from Location:
 * - billRate
 * - purchaseOrderNumber
 * - salesTaxRate
 *
 * Site exists only for grouping/traceability.
 */
data class InvoiceGenerationLocationSite(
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

    val billRate: BigDecimal?,
    val purchaseOrderNumber: String?,
    val salesTaxRate: BigDecimal,
)

/**
 * One Shift Hours Calculation period consumed by Billing.
 *
 * is_processed lives at this level. Invoice generation will mark these exact
 * IDs as processed in the same transaction in which the Draft invoice is
 * created.
 */
data class InvoiceGenerationPeriod(
    val periodId: UUID,
    val sequence: Int,
    val startUtc: Instant,
    val endUtc: Instant,

    val regularHours: BigDecimal,
    val overtimeHours: BigDecimal,
    val doubleTimeHours: BigDecimal,
    val holidayHours: BigDecimal,
)

/**
 * Billable Shift source data aggregated from unprocessed BILLING periods.
 *
 * A Shift may have multiple periods because the hours engine splits at
 * calculation-day or operational-week boundaries.
 */
data class InvoiceGenerationShift(
    val shiftId: UUID,
    val companyId: UUID,
    val clientId: UUID,

    val location: InvoiceGenerationLocationSite,

    val employeeId: UUID?,
    val employeeName: String?,

    val shiftStartLocal: LocalDateTime,
    val shiftEndLocal: LocalDateTime,

    val billingClockInUtc: Instant?,
    val billingClockOutUtc: Instant?,

    val billableOt: Boolean,

    val periods: List<InvoiceGenerationPeriod>,
) {
    val shiftDate: LocalDate
        get() = shiftStartLocal.toLocalDate()

    val regularHours: BigDecimal
        get() = periods.sumOf { it.regularHours }

    val overtimeHours: BigDecimal
        get() = periods.sumOf { it.overtimeHours }

    val doubleTimeHours: BigDecimal
        get() = periods.sumOf { it.doubleTimeHours }

    val holidayHours: BigDecimal
        get() = periods.sumOf { it.holidayHours }

    val periodIds: List<UUID>
        get() = periods.map { it.periodId }
}

/**
 * Contract Additional Item already scoped to a Location.
 *
 * In SINGLE_SITE mode the item is inherited into every Site invoice belonging
 * to the Location. In COMBINED mode it is added once to the Location block.
 */
data class InvoiceGenerationAdditionalItem(
    val contractAdditionalItemId: UUID,
    val contractVersionId: UUID,

    val locationId: UUID,
    val locationName: String,

    val additionalItemId: UUID,
    val itemName: String,
    val itemDescription: String?,

    val quantity: Int,
    val unitPrice: BigDecimal,
) {
    val amount: BigDecimal
        get() = unitPrice.multiply(quantity.toBigDecimal())
}
