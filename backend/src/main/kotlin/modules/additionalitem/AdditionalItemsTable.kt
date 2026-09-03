package com.modules.additionalitem

import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object AdditionalItemsTable : Table("additional_items") {
    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)

    val name = varchar("name", 150)
    val description = varchar("description", 500).nullable()

    val createdAt = timestampWithTimeZone("created_at")
    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}
