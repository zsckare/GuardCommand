package com.modules.patrols

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ShiftPatrolsTable :
    Table("shift_patrols") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val shiftId =
        javaUUID("shift_id")

    val sourcePatrolTemplateId =
        javaUUID(
            "source_patrol_template_id"
        )

    val name =
        varchar(
            "name",
            200,
        )

    val description =
        text("description")
            .nullable()

    val scheduledAt =
        timestampWithTimeZone(
            "scheduled_at"
        ).nullable()

    val status =
        varchar(
            "status",
            20,
        )

    val startedAt =
        timestampWithTimeZone(
            "started_at"
        ).nullable()

    val completedAt =
        timestampWithTimeZone(
            "completed_at"
        ).nullable()

    val assignedByEmployeeId =
        javaUUID(
            "assigned_by_employee_id"
        )

    val assignedAt =
        timestampWithTimeZone(
            "assigned_at"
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

object ShiftPatrolCheckpointsTable :
    Table("shift_patrol_checkpoints") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val shiftPatrolId =
        javaUUID(
            "shift_patrol_id"
        )

    val sourceCheckpointId =
        javaUUID(
            "source_checkpoint_id"
        ).nullable()

    val name =
        varchar(
            "name",
            200,
        )

    val instructions =
        text("instructions")
            .nullable()

    val sortOrder =
        integer("sort_order")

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
     * Completion evidence metadata.
     *
     * Metadatos de evidencia de finalización.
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