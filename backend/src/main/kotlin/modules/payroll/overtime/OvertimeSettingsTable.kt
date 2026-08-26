package com.modules.payroll.overtime

import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object OvertimeSettingsTable :
    Table("overtime_settings") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")
            .references(
                CompaniesTable.id
            )

    val stateId =
        javaUUID("state_id")
            .references(
                UsStatesTable.id
            )

    val dailyOvertimeActive =
        bool("daily_ot_active")

    val dailyOvertimeMinimumHours =
        decimal(
            name = "daily_ot_min_hours",
            precision = 6,
            scale = 2,
        )

    val dailyOvertimeMultiplier =
        decimal(
            name = "daily_ot_multiplier",
            precision = 6,
            scale = 3,
        )

    val dailyDoubleOvertimeActive =
        bool("daily_double_ot_active")

    val dailyDoubleOvertimeMinimumHours =
        decimal(
            name = "daily_double_ot_min_hours",
            precision = 6,
            scale = 2,
        )

    val dailyDoubleOvertimeMultiplier =
        decimal(
            name = "daily_double_ot_multiplier",
            precision = 6,
            scale = 3,
        )

    val weeklyOvertimeActive =
        bool("weekly_ot_active")

    val weeklyOvertimeMinimumHours =
        decimal(
            name = "weekly_ot_min_hours",
            precision = 6,
            scale = 2,
        )

    val weeklyOvertimeMultiplier =
        decimal(
            name = "weekly_ot_multiplier",
            precision = 6,
            scale = 3,
        )

    val weeklyDoubleOvertimeActive =
        bool("weekly_double_ot_active")

    val weeklyDoubleOvertimeMinimumHours =
        decimal(
            name = "weekly_double_ot_min_hours",
            precision = 6,
            scale = 2,
        )

    val weeklyDoubleOvertimeMultiplier =
        decimal(
            name = "weekly_double_ot_multiplier",
            precision = 6,
            scale = 3,
        )

    val seventhDayOvertimeActive =
        bool("seventh_day_ot_active")

    val seventhDayOvertimeMinimumHours =
        decimal(
            name = "seventh_day_ot_min_hours",
            precision = 6,
            scale = 2,
        )

    val seventhDayOvertimeMultiplier =
        decimal(
            name = "seventh_day_ot_multiplier",
            precision = 6,
            scale = 3,
        )

    val seventhDayDoubleOvertimeActive =
        bool(
            "seventh_day_double_ot_active"
        )

    val seventhDayDoubleOvertimeMinimumHours =
        decimal(
            name =
                "seventh_day_double_ot_min_hours",
            precision = 6,
            scale = 2,
        )

    val seventhDayDoubleOvertimeMultiplier =
        decimal(
            name =
                "seventh_day_double_ot_multiplier",
            precision = 6,
            scale = 3,
        )

    val allowPyramidOvertime =
        bool("allow_pyramid_ot")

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