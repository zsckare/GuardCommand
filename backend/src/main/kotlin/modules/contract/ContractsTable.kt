package com.modules.contract

import com.modules.client.ClientsTable
import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import org.jetbrains.exposed.v1.core.java.javaUUID

object ContractsTable : Table("contracts") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val clientId =
        javaUUID("client_id")
            .references(
                ClientsTable.id
            )

    val contractNumber =
        varchar(
            "contract_number",
            length = 100,
        )

    val name =
        varchar(
            "name",
            length = 200,
        )

    val createdAt =
        timestampWithTimeZone(
            "created_at"
        )

    val updatedAt =
        timestampWithTimeZone(
            "updated_at"
        )

    override val primaryKey =
        PrimaryKey(id)
}