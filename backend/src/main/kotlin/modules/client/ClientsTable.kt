package com.modules.client

import com.modules.branch.BranchesTable
import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ClientsTable : Table("clients") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val branchId =
        javaUUID("branch_id")
            .references(
                BranchesTable.id
            )
            .nullable()

    val code =
        varchar(
            "code",
            length = 50,
        )

    val name =
        varchar(
            "name",
            length = 200,
        )

    val status =
        varchar(
            "status",
            length = 20,
        )

    val contactName =
        varchar(
            "contact_name",
            length = 200,
        )
            .nullable()

    val contactEmail =
        varchar(
            "contact_email",
            length = 320,
        )
            .nullable()

    val contactPhone =
        varchar(
            "contact_phone",
            length = 50,
        )
            .nullable()

    val billingEmail =
        varchar(
            "billing_email",
            length = 320,
        )
            .nullable()

    val address =
        varchar(
            "address",
            length = 500,
        )
            .nullable()

    val aptSuite =
        varchar(
            "apt_suite",
            length = 100,
        )
            .nullable()

    val createdAt =
        timestampWithTimeZone(
            "created_at",
        )

    val updatedAt =
        timestampWithTimeZone(
            "updated_at",
        )

    override val primaryKey =
        PrimaryKey(id)
}