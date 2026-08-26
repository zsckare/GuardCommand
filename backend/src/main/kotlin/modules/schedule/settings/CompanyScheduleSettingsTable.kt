package com.modules.schedule.settings

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.time
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object CompanyScheduleSettingsTable :
    Table("company_schedule_settings") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val weekStartDay =
        varchar(
            "week_start_day",
            20,
        )

    val weekStartTime =
        time(
            "week_start_time",
        )

    val payrollSplitDay =
        bool(
            "payroll_split_day",
        )

    val billingSplitDay =
        bool(
            "billing_split_day",
        )
    val useMilitaryTime =
        bool(
            "use_military_time",
        )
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