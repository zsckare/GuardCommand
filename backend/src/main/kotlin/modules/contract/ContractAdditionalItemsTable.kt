package com.modules.contract

import com.modules.additionalitem.AdditionalItemsTable
import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ContractAdditionalItemsTable : Table("contract_additional_items") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val contractVersionId =
        javaUUID("contract_version_id")
            .references(ContractVersionsTable.id)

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
