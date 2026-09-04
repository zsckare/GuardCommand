package com.modules.billing.invoice

import com.modules.client.ClientsTable
import com.modules.company.CompaniesTable
import com.modules.contract.ContractVersionsTable
import com.modules.contract.ContractsTable
import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object InvoicesTable : Table("invoices") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val invoiceRunId =
        javaUUID("invoice_run_id")
            .references(InvoiceRunsTable.id)

    val clientId =
        javaUUID("client_id")
            .references(ClientsTable.id)

    val contractId =
        javaUUID("contract_id")
            .references(ContractsTable.id)

    val contractVersionId =
        javaUUID("contract_version_id")
            .references(ContractVersionsTable.id)

    val invoiceNumber =
        varchar("invoice_number", 50)
            .nullable()

    val periodFrom = date("period_from")
    val periodTo = date("period_to")

    val invoiceDate = date("invoice_date")
    val dueDate = date("due_date").nullable()

    val status = varchar("status", 20)

    val billingName = varchar("billing_name", 200)
    val billingAddressLine1 = varchar("billing_address_line_1", 300).nullable()
    val billingAddressLine2 = varchar("billing_address_line_2", 300).nullable()
    val billingCity = varchar("billing_city", 150).nullable()
    val billingState = varchar("billing_state", 150).nullable()
    val billingPostalCode = varchar("billing_postal_code", 30).nullable()
    val billingCountry = varchar("billing_country", 100).nullable()

    val sellerName = varchar("seller_name", 255).nullable()
    val sellerAddressLine1 = varchar("seller_address_line_1", 300).nullable()
    val sellerAddressLine2 = varchar("seller_address_line_2", 300).nullable()
    val sellerCity = varchar("seller_city", 150).nullable()
    val sellerState = varchar("seller_state", 150).nullable()
    val sellerPostalCode = varchar("seller_postal_code", 30).nullable()
    val sellerCountry = varchar("seller_country", 100).nullable()
    val sellerPhone = varchar("seller_phone", 50).nullable()
    val sellerBillingEmail = varchar("seller_billing_email", 320).nullable()
    val sellerLogoUrl = varchar("seller_logo_url", 1000).nullable()
    val sellerLogoStorageKey = varchar("seller_logo_storage_key", 1000).nullable()
    val sellerLogoFileName = varchar("seller_logo_file_name", 255).nullable()
    val sellerLogoMimeType = varchar("seller_logo_mime_type", 100).nullable()
    val invoiceFooter = text("invoice_footer").nullable()
    val paymentInstructions = text("payment_instructions").nullable()

    val notes = text("notes").nullable()

    val subtotal = decimal("subtotal", precision = 14, scale = 2)
    val salesTaxTotal = decimal("sales_tax_total", precision = 14, scale = 2)
    val total = decimal("total", precision = 14, scale = 2)

    val createdByEmployeeId =
        javaUUID("created_by_employee_id")
            .references(EmployeesTable.id)

    val finalizedByEmployeeId =
        javaUUID("finalized_by_employee_id")
            .references(EmployeesTable.id)
            .nullable()

    val finalizedAt = timestampWithTimeZone("finalized_at").nullable()
    val voidedAt = timestampWithTimeZone("voided_at").nullable()

    val createdAt = timestampWithTimeZone("created_at")
    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}
