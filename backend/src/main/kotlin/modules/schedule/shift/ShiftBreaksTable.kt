package com.modules.schedule.shift

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ShiftBreaksTable :
    Table("shift_breaks") {

    val id =
        javaUUID("id")

    val shiftId =
        javaUUID("shift_id")

    val breakTypeId =
        javaUUID("break_type_id")

    val startLocalDateTime =
        datetime(
            "start_local_datetime"
        )
            .nullable()

    val endLocalDateTime =
        datetime(
            "end_local_datetime"
        )
            .nullable()

    val durationMinutes =
        integer(
            "duration_minutes"
        )

    /*
     * Actual UTC break clocks recorded by the employee.
     */
    val employeeClockInUtc =
        timestampWithTimeZone(
            "employee_clock_in_utc"
        )
            .nullable()

    val employeeClockOutUtc =
        timestampWithTimeZone(
            "employee_clock_out_utc"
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
