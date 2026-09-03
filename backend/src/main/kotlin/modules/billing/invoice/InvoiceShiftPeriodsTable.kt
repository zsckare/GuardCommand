package com.modules.billing.invoice

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/**
 * Technical table that keeps the exact Shift Hours Calculation periods consumed
 * by each invoice Shift.
 *
 * We intentionally keep the period foreign key as a UUID column instead of
 * referencing an Exposed Table object because Shift Hours persistence currently
 * uses SQL-focused repository code rather than Exposed table declarations.
 * Database-level referential integrity is still enforced by V95.
 */
object InvoiceShiftPeriodsTable : Table("invoice_shift_periods") {
    val id = javaUUID("id")

    val invoiceShiftId =
        javaUUID("invoice_shift_id")
            .references(InvoiceShiftsTable.id)

    val shiftHoursCalculationPeriodId =
        javaUUID("shift_hours_calculation_period_id")

    val createdAt = timestampWithTimeZone("created_at")

    override val primaryKey = PrimaryKey(id)
}
