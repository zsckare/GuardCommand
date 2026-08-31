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

    /*
     * Number of minutes after the scheduled start time
     * during which an employee may still clock in
     * without being considered late.
     */
    val clockInGraceMinutes =
        integer(
            "clock_in_grace_minutes",
        )

    /*
     * Number of minutes after the scheduled end time
     * before a shift is considered to have a
     * missing Clock Out.
     */
    val clockOutGraceMinutes =
        integer(
            "clock_out_grace_minutes",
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