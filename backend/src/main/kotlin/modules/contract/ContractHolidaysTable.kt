package com.modules.contract

import com.modules.company.CompaniesTable
import com.modules.payroll.holiday.HolidaysTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ContractHolidaysTable :
    Table("contract_holidays") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val contractVersionId =
        javaUUID(
            "contract_version_id"
        )
            .references(
                ContractVersionsTable.id
            )

    val holidayId =
        javaUUID("holiday_id")
            .references(
                HolidaysTable.id
            )

    val rateType =
        varchar(
            "rate_type",
            length = 20,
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