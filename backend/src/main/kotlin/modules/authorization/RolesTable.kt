package com.modules.authorization

import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object RolesTable : Table("roles") {

    val id = javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(CompaniesTable.id)
            .nullable()

    val name =
        varchar("name", 100)

    val scope =
        varchar("scope", 30)

    val description =
        text("description")
            .nullable()

    val status =
        varchar("status", 30)

    val createdAt =
        timestampWithTimeZone("created_at")

    val updatedAt =
        timestampWithTimeZone("updated_at")

    override val primaryKey =
        PrimaryKey(id)
}