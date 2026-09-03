package com.modules.billing.invoice

import java.time.Instant
import java.util.UUID

/**
 * Technical link between an invoiced Shift and the exact Shift Hours
 * Calculation periods consumed by Billing.
 */
data class InvoiceShiftPeriod(
    val id: UUID,
    val invoiceShiftId: UUID,
    val shiftHoursCalculationPeriodId: UUID,
    val createdAt: Instant,
)
