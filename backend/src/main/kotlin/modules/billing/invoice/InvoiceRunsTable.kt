package com.modules.billing.invoice

import com.modules.company.CompaniesTable
import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object InvoiceRunsTable : Table("invoice_runs") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val periodFrom = date("period_from")
    val periodTo = date("period_to")

    val status = varchar("status", 20)

    val generatedInvoiceCount = integer("generated_invoice_count")

    val subtotal = decimal("subtotal", precision = 14, scale = 2)
    val salesTaxTotal = decimal("sales_tax_total", precision = 14, scale = 2)
    val total = decimal("total", precision = 14, scale = 2)

    val failureMessage = varchar("failure_message", 1000).nullable()

    val createdByEmployeeId =
        javaUUID("created_by_employee_id")
            .references(EmployeesTable.id)

    val createdAt = timestampWithTimeZone("created_at")
    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}
