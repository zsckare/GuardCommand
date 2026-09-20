package com.modules.schedule.week

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object PublishedScheduleChangesTable : Table("published_schedule_changes") {
    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val shiftId = javaUUID("shift_id")
    val changedByEmployeeId = javaUUID("changed_by_employee_id")
    val reason = text("reason")
    val previousSnapshot = text("previous_snapshot")
    val newSnapshot = text("new_snapshot")
    val changedAt = timestampWithTimeZone("changed_at")
    override val primaryKey = PrimaryKey(id)
}
