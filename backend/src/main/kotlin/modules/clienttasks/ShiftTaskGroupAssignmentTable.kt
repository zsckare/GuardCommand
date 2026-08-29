package com.modules.clienttasks

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object ShiftTaskGroupAssignmentsTable :
    Table("shift_task_group_assignments") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val shiftId =
        javaUUID("shift_id")

    val taskGroupId =
        javaUUID("task_group_id")

    val assignedByEmployeeId =
        javaUUID("assigned_by_employee_id")

    val assignedAt =
        timestampWithTimeZone("assigned_at")

    override val primaryKey =
        PrimaryKey(id)
}
