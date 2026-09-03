package com.modules.billing.invoice

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Snapshot of one Shift included in an invoice Location.
 */
data class InvoiceShift(
    val id: UUID,
    val companyId: UUID,
    val invoiceLocationId: UUID,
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
    val holidayMultiplier: BigDecimal,
    val subtotal: BigDecimal,
    val createdAt: Instant,
    val updatedAt: Instant,
)
