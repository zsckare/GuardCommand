package com.modules.site

import com.modules.company.CompaniesTable
import com.modules.location.LocationsTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object SitesTable : Table("sites") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val locationId =
        javaUUID("location_id")
            .references(
                LocationsTable.id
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