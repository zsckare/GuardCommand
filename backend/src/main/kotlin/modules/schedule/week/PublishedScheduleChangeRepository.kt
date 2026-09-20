package com.modules.schedule.week

import com.modules.schedule.shift.Shift
import org.jetbrains.exposed.v1.jdbc.insert
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class PublishedScheduleChangeRepository {
    fun recordInTransaction(companyId: UUID, before: Shift, after: Shift, actorEmployeeId: UUID, reason: String) {
        PublishedScheduleChangesTable.insert {
            it[id] = UUID.randomUUID()
            it[PublishedScheduleChangesTable.companyId] = companyId
            it[shiftId] = after.id
            it[changedByEmployeeId] = actorEmployeeId
            it[PublishedScheduleChangesTable.reason] = reason
            it[previousSnapshot] = snapshot(before)
            it[newSnapshot] = snapshot(after)
            it[changedAt] = OffsetDateTime.now(ZoneOffset.UTC)
        }
    }
    private fun snapshot(shift: Shift) = listOf(
        "branchId=${shift.branchId}", "clientId=${shift.clientId}", "locationId=${shift.locationId}",
        "siteId=${shift.siteId}", "employeeId=${shift.employeeId}", "start=${shift.startLocalDateTime}",
        "end=${shift.endLocalDateTime}", "billableOt=${shift.billableOt}", "billableOnly=${shift.billableOnly}",
        "notes=${shift.notes ?: ""}", "version=${shift.version}"
    ).joinToString("|")
}
