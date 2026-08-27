// EmployeeAvailabilityExceptionsTable.kt
package com.modules.employeeavailability

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.javatime.time

object EmployeeAvailabilityExceptionsTable :
    Table(
        name =
            "employee_availability_exceptions",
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

    val date =
        date(
            "date",
        )

    val available =
        bool(
            "available",
        )

    val startTime =
        time(
            "start_time",
        )
            .nullable()

    val endTime =
        time(
            "end_time",
        )
            .nullable()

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