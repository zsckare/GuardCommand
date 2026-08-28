package com.modules.schedule.shiftseries

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.time
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ShiftSeriesTable :
    Table("shift_series") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val branchId =
        javaUUID("branch_id")

    val clientId =
        javaUUID("client_id")

    val locationId =
        javaUUID("location_id")

    val siteId =
        javaUUID("site_id")
            .nullable()

    val employeeId =
        javaUUID("employee_id")
            .nullable()

    val startDate =
        date("start_date")

    val endDate =
        date("end_date")

    val startTime =
        time("start_time")

    val endTime =
        time("end_time")

    /*
     * Comma-separated DayOfWeek names:
     * MONDAY,WEDNESDAY,FRIDAY
     */
    val daysOfWeek =
        varchar(
            "days_of_week",
            100,
        )

    val billableOt =
        bool("billable_ot")

    val billableOnly =
        bool("billable_only")

    val notes =
        text("notes")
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
