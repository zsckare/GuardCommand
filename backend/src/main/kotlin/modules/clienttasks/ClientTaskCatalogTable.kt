package com.modules.clienttasks

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ClientTaskCatalogTable :
    Table("client_task_catalog") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val clientId =
        javaUUID("client_id")

    val name =
        varchar(
            "name",
            200,
        )

    val instructions =
        text("instructions")
            .nullable()

    /*
     * Execution requirements copied into operational Shift Task snapshots.
     *
     * Requisitos de ejecución copiados a snapshots operacionales.
     */
    val requireNote =
        bool("require_note")

    val requirePhoto =
        bool("require_photo")

    val requireGps =
        bool("require_gps")

    val status =
        varchar(
            "status",
            20,
        )

    val createdByEmployeeId =
        javaUUID(
            "created_by_employee_id"
        )

    val updatedByEmployeeId =
        javaUUID(
            "updated_by_employee_id"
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