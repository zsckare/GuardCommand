// EmployeeAvailabilityRulesTable.kt
package com.modules.employeeavailability

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.javatime.time


object EmployeeAvailabilityRulesTable :
    Table(
        name =
            "employee_availability_rules",
    ) {

    val id =
        javaUUID(
            "id",
        )

    val companyId =
        javaUUID(
            "company_id",
        )

    val employeeId =
        javaUUID(
            "employee_id",
        )

    val dayOfWeek =
        varchar(
            name =
                "day_of_week",

            length =
                16,
        )

    val startTime =
        time(
            "start_time",
        )

    val endTime =
        time(
            "end_time",
        )

    val createdAt =
        datetime(
            "created_at",
        )

    val updatedAt =
        datetime(
            "updated_at",
        )

    override val primaryKey =
        PrimaryKey(
            id,
        )
}