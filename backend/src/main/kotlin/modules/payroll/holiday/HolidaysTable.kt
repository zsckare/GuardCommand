package com.modules.payroll.holiday

import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object HolidaysTable : Table("holidays") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val name =
        varchar(
            "name",
            length = 150,
        )

    val date =
        date("date")

    val year =
        integer("year")

    val active =
        bool("active")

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