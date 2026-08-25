package com.modules.contract

import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ContractVersionsTable :
    Table("contract_versions") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val contractId =
        javaUUID("contract_id")
            .references(
                ContractsTable.id
            )

    val version =
        integer("version")

    val status =
        varchar(
            "status",
            length = 20,
        )

    val invoiceGenerationFrequency =
        varchar(
            "invoice_generation_frequency",
            length = 30,
        )

    val invoiceGenerationMode =
        varchar(
            "invoice_generation_mode",
            length = 30,
        )

    val allowEarlyCheckIn =
        bool(
            "allow_early_check_in"
        )

    val overtimeMultiplier =
        decimal(
            "overtime_multiplier",
            precision = 6,
            scale = 2,
        )

    val doubleTimeMultiplier =
        decimal(
            "double_time_multiplier",
            precision = 6,
            scale = 2,
        )

    val effectiveDate =
        date(
            "effective_date"
        )
            .nullable()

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