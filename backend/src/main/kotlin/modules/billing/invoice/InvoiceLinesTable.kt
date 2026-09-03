package com.modules.billing.invoice

import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object InvoiceLinesTable : Table("invoice_lines") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val invoiceLocationId =
        javaUUID("invoice_location_id")
            .references(InvoiceLocationsTable.id)

    val invoiceShiftId =
        javaUUID("invoice_shift_id")
            .references(InvoiceShiftsTable.id)
            .nullable()

    val type = varchar("type", 30)
    val description = varchar("description", 500)

    val quantity = decimal("quantity", precision = 10, scale = 4)
    val unitPrice = decimal("unit_price", precision = 14, scale = 4)
    val amount = decimal("amount", precision = 14, scale = 2)

    val taxable = bool("taxable")

    val sourceType = varchar("source_type", 40).nullable()
    val sourceId = javaUUID("source_id").nullable()

    val sortOrder = integer("sort_order")

    val createdAt = timestampWithTimeZone("created_at")
    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}
