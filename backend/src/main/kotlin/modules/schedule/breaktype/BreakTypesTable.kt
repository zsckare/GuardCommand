package com.modules.schedule.breaktype

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object BreakTypesTable :
    Table("break_types") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val code =
        varchar(
            "code",
            50,
        )

    val name =
        varchar(
            "name",
            100,
        )

    val payrollTreatment =
        varchar(
            "payroll_treatment",
            20,
        )

    val billingTreatment =
        varchar(
            "billing_treatment",
            20,
        )

    val defaultDurationMinutes =
        integer(
            "default_duration_minutes"
        )
            .nullable()

    val status =
        varchar(
            "status",
            20,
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