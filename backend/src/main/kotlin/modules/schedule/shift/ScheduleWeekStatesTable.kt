package com.modules.schedule.week

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ScheduleWeekStatesTable :
    Table("schedule_week_states") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val branchId =
        javaUUID("branch_id")

    val weekStart =
        date(
            "week_start"
        )

    val published =
        bool(
            "published"
        )

    val publishedAt =
        timestampWithTimeZone(
            "published_at"
        )
            .nullable()

    val publishedByEmployeeId =
        javaUUID(
            "published_by_employee_id"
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