package com.modules.location

import com.modules.branch.BranchesTable
import com.modules.client.ClientsTable
import com.modules.company.CompaniesTable
import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object LocationsTable : Table("locations") {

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

    val branchId =
        javaUUID("branch_id")
            .references(
                BranchesTable.id
            )
            .nullable()

    val name =
        varchar(
            "name",
            length = 200,
        )

    val addressLine1 =
        varchar(
            "address_line_1",
            length = 300,
        )
            .nullable()

    val addressLine2 =
        varchar(
            "address_line_2",
            length = 300,
        )
            .nullable()

    val city =
        varchar(
            "city",
            length = 150,
        )
            .nullable()

    val state =
        varchar(
            "state",
            length = 150,
        )
            .nullable()

    val postalCode =
        varchar(
            "postal_code",
            length = 30,
        )
            .nullable()

    val country =
        varchar(
            "country",
            length = 100,
        )
            .nullable()

    val timezone =
        varchar(
            "timezone",
            length = 100,
        )
            .nullable()

    val status =
        varchar(
            "status",
            length = 20,
        )

    val payRate =
        decimal(
            "pay_rate",
            precision = 12,
            scale = 2,
        )
            .nullable()

    val billRate =
        decimal(
            "bill_rate",
            precision = 12,
            scale = 2,
        )
            .nullable()

    val purchaseOrderNumber =
        varchar(
            "purchase_order_number",
            length = 100,
        )
            .nullable()

    val salesTaxRate =
        decimal(
            "sales_tax_rate",
            precision = 7,
            scale = 4,
        )

    val supervisorEmployeeId =
        javaUUID(
            "supervisor_employee_id"
        )
            .references(
                EmployeesTable.id
            )
            .nullable()

    val geofenceActive =
        bool(
            "geofence_active"
        )

    val geofenceRadius =
        decimal(
            "geofence_radius",
            precision = 8,
            scale = 2,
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