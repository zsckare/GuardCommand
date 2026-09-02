package com.modules.tasks

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ShiftTasksTable :
    Table("shift_tasks") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val shiftId =
        javaUUID("shift_id")

    val sourceTaskCatalogId =
        javaUUID(
            "source_task_catalog_id"
        ).nullable()

    val sourceTaskGroupId =
        javaUUID(
            "source_task_group_id"
        ).nullable()

    val title =
        varchar(
            "title",
            200,
        )

    val instructions =
        text("instructions")
            .nullable()

    val sortOrder =
        integer("sort_order")

    val dueAt =
        timestampWithTimeZone(
            "due_at"
        ).nullable()

    val required =
        bool("required")

    /*
     * Execution requirements.
     *
     * Requisitos de ejecución.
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

    val completedAt =
        timestampWithTimeZone(
            "completed_at"
        ).nullable()

    val completedByEmployeeId =
        javaUUID(
            "completed_by_employee_id"
        ).nullable()

    /*
     * Completion metadata.
     *
     * Metadatos capturados al completar la Task.
     */
    val completionNote =
        text("completion_note")
            .nullable()

    val completionLatitude =
        double("completion_latitude")
            .nullable()

    val completionLongitude =
        double("completion_longitude")
            .nullable()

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