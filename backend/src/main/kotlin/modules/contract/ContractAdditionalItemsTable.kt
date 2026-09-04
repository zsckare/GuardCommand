package com.modules.contract

import com.modules.additionalitem.AdditionalItemsTable
import com.modules.company.CompaniesTable
import com.modules.location.LocationsTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/**
 * Additional Items attached to a Contract Version and scoped to a Location.
 *
 * A Location-level item is inherited by every Site that belongs to that
 * Location when invoices are generated. The same catalog item may therefore be
 * configured at multiple Locations in the same Contract Version.
 */
object ContractAdditionalItemsTable : Table("contract_additional_items") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val contractVersionId =
        javaUUID("contract_version_id")
            .references(ContractVersionsTable.id)

    /**
     * Nullable only so versions created before V97 can still be loaded.
     * ContractService requires this field for every new/updated item.
     */
    val locationId =
        javaUUID("location_id")
            .references(LocationsTable.id)
            .nullable()

    val locationName =
        varchar("location_name", 200)
            .nullable()

    val additionalItemId =
        javaUUID("additional_item_id")
            .references(AdditionalItemsTable.id)

    val itemName = varchar("item_name", 150)
    val itemDescription = varchar("item_description", 500).nullable()
    val quantity = integer("quantity")
    val unitPrice = decimal("unit_price", precision = 12, scale = 2)

    val createdAt = timestampWithTimeZone("created_at")
    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}
