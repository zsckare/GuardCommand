package com.modules.billing.invoice

import com.modules.company.CompaniesTable
import com.modules.location.LocationsTable
import com.modules.site.SitesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/**
 * Stores one financial Location/Site block inside an invoice.
 *
 * Even for COMBINED invoices we keep Sites separated because each Site must
 * retain its own Shift and Additional Item detail. Sales Tax and PO Number are
 * inherited from Location and snapshot here.
 */
object InvoiceLocationsTable : Table("invoice_locations") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val invoiceId =
        javaUUID("invoice_id")
            .references(InvoicesTable.id)

    val locationId =
        javaUUID("location_id")
            .references(LocationsTable.id)

    val siteId =
        javaUUID("site_id")
            .references(SitesTable.id)
            .nullable()

    val locationName = varchar("location_name", 200)
    val siteName = varchar("site_name", 200).nullable()

    val locationAddressLine1 =
        varchar("location_address_line_1", 300)
            .nullable()

    val locationAddressLine2 =
        varchar("location_address_line_2", 300)
            .nullable()

    val locationCity =
        varchar("location_city", 150)
            .nullable()

    val locationState =
        varchar("location_state", 150)
            .nullable()

    val locationPostalCode =
        varchar("location_postal_code", 30)
            .nullable()

    val locationCountry =
        varchar("location_country", 100)
            .nullable()

    val purchaseOrderNumber =
        varchar("purchase_order_number", 100)
            .nullable()

    val salesTaxRate =
        decimal(
            "sales_tax_rate",
            precision = 7,
            scale = 4,
        )

    val subtotal =
        decimal(
            "subtotal",
            precision = 14,
            scale = 2,
        )

    val salesTaxAmount =
        decimal(
            "sales_tax_amount",
            precision = 14,
            scale = 2,
        )

    val total =
        decimal(
            "total",
            precision = 14,
            scale = 2,
        )

    val sortOrder = integer("sort_order")

    val createdAt =
        timestampWithTimeZone("created_at")

    val updatedAt =
        timestampWithTimeZone("updated_at")

    override val primaryKey =
        PrimaryKey(id)
}
