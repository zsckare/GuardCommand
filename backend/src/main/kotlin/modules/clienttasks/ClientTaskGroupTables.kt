package com.modules.clienttasks

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ClientTaskGroupsTable :
    Table("client_task_groups") {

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

    val description =
        text("description")
            .nullable()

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

object ClientTaskGroupItemsTable :
    Table("client_task_group_items") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val taskGroupId =
        javaUUID("task_group_id")

    val taskCatalogId =
        javaUUID("task_catalog_id")

    val sortOrder =
        integer("sort_order")

    val dueOffsetMinutes =
        integer("due_offset_minutes")
            .nullable()

    val required =
        bool("required")

    val createdAt =
        timestampWithTimeZone(
            "created_at"
        )

    override val primaryKey =
        PrimaryKey(id)
}

object ClientTaskGroupAssignmentsTable :
    Table("client_task_group_assignments") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val clientId =
        javaUUID("client_id")

    val taskGroupId =
        javaUUID("task_group_id")

    val locationId =
        javaUUID("location_id")

    val siteId =
        javaUUID("site_id")
            .nullable()

    val createdAt =
        timestampWithTimeZone(
            "created_at"
        )

    override val primaryKey =
        PrimaryKey(id)
}
