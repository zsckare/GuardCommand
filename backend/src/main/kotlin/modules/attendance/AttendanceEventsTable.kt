package com.modules.attendance

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/**
 * Immutable audit log for Shift attendance actions.
 *
 * Current attendance state still lives on the Shift. This table explains how
 * that state was produced and preserves both the effective attendance time and
 * the real time the action was recorded by GuardCommand.
 */
object AttendanceEventsTable :
    Table("attendance_events") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val branchId =
        javaUUID("branch_id")

    val shiftId =
        javaUUID("shift_id")

    val employeeId =
        javaUUID("employee_id")

    val action =
        varchar(
            "action",
            30,
        )

    /**
     * ColumnSet already defines a member named source, so the Kotlin property
     * uses actionSource while the physical SQL column remains "source".
     */
    val actionSource =
        varchar(
            "source",
            40,
        )

    val performedByEmployeeId =
        javaUUID(
            "performed_by_employee_id",
        )

    val effectiveAt =
        timestampWithTimeZone(
            "effective_at",
        )

    val recordedAt =
        timestampWithTimeZone(
            "recorded_at",
        )

    val createdAt =
        timestampWithTimeZone(
            "created_at",
        )

    override val primaryKey =
        PrimaryKey(id)
}
