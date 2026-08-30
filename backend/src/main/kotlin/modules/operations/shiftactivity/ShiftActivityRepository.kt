package com.modules.operations.shiftactivity

import com.database.dbQuery
import com.modules.dar.DarEntriesTable
import com.modules.incidents.IncidentReportsTable
import com.modules.incidents.IncidentSeverity
import com.modules.patrols.ShiftPatrolCheckpointsTable
import com.modules.patrols.ShiftPatrolStatus
import com.modules.patrols.ShiftPatrolsTable
import com.modules.postorders.PostOrderAcknowledgementsTable
import com.modules.postorders.PostOrderVersionsTable
import com.modules.postorders.PostOrdersTable
import com.modules.schedule.breaktype.BreakTypesTable
import com.modules.schedule.shift.Shift
import com.modules.schedule.shift.ShiftBreaksTable
import com.modules.schedule.shift.ShiftLifecycleStatus
import com.modules.schedule.shift.ShiftPublicationStatus
import com.modules.schedule.shift.ShiftsTable
import com.modules.tasks.ShiftTaskStatus
import com.modules.tasks.ShiftTasksTable
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * Read-only query repository for Operations -> Shift Activity.
 *
 * Shift Activity is intentionally a projection over existing operational data;
 * no ShiftActivity source-of-truth table is introduced.
 */
class ShiftActivityRepository {

    suspend fun find(
        companyId: UUID,
        accessibleBranchIds: List<UUID>,
        from: LocalDateTime,
        to: LocalDateTime,
        branchId: UUID? = null,
        clientId: UUID? = null,
        locationId: UUID? = null,
        siteId: UUID? = null,
        employeeId: UUID? = null,
        lifecycleStatus: ShiftLifecycleStatus? = null,
    ): List<Shift> = dbQuery {
        if (accessibleBranchIds.isEmpty()) {
            return@dbQuery emptyList()
        }

        var condition: Op<Boolean> =
            (ShiftsTable.companyId eq companyId) and
                    (ShiftsTable.branchId inList accessibleBranchIds) and
                    (ShiftsTable.startLocalDateTime less to) and
                    (ShiftsTable.endLocalDateTime greater from)

        if (branchId != null) {
            condition = condition and (ShiftsTable.branchId eq branchId)
        }
        if (clientId != null) {
            condition = condition and (ShiftsTable.clientId eq clientId)
        }
        if (locationId != null) {
            condition = condition and (ShiftsTable.locationId eq locationId)
        }
        if (siteId != null) {
            condition = condition and (ShiftsTable.siteId eq siteId)
        }
        if (employeeId != null) {
            condition = condition and (ShiftsTable.employeeId eq employeeId)
        }
        if (lifecycleStatus != null) {
            condition = condition and
                    (ShiftsTable.lifecycleStatus eq lifecycleStatus.name)
        } else {
            // Cancelled shifts are hidden by default. They are only returned
            // when CANCELLED is explicitly selected in the lifecycle filter.
            condition = condition and
                    (ShiftsTable.lifecycleStatus neq ShiftLifecycleStatus.CANCELLED.name)
        }

        ShiftsTable
            .selectAll()
            .where { condition }
            .map { it.toActivityShift() }
            .sortedByDescending { it.startLocalDateTime }
    }

    /** Finds one Shift while preserving company isolation. */
    suspend fun findById(
        companyId: UUID,
        shiftId: UUID,
    ): Shift? = dbQuery {
        ShiftsTable
            .selectAll()
            .where {
                (ShiftsTable.companyId eq companyId) and
                        (ShiftsTable.id eq shiftId)
            }
            .singleOrNull()
            ?.toActivityShift()
    }

    /** Loads operational counters for the requested Shift IDs. */
    internal suspend fun findOperationalSummaries(
        companyId: UUID,
        shiftIds: List<UUID>,
    ): Map<UUID, ShiftActivityOperationalSummary> = dbQuery {
        if (shiftIds.isEmpty()) {
            return@dbQuery emptyMap()
        }

        data class MutableSummary(
            var taskCompletedCount: Int = 0,
            var taskTotalCount: Int = 0,
            var requiredTaskIncompleteCount: Int = 0,
            var patrolCompletedCount: Int = 0,
            var patrolTotalCount: Int = 0,
            var darCount: Int = 0,
            var incidentCount: Int = 0,
            var highestIncidentSeverity: IncidentSeverity? = null,
        )

        val summaries = shiftIds.associateWith { MutableSummary() }.toMutableMap()

        ShiftTasksTable
            .selectAll()
            .where {
                (ShiftTasksTable.companyId eq companyId) and
                        (ShiftTasksTable.shiftId inList shiftIds)
            }
            .forEach { row ->
                val summary = summaries.getValue(row[ShiftTasksTable.shiftId])
                summary.taskTotalCount++
                if (row[ShiftTasksTable.status] == ShiftTaskStatus.COMPLETED.name) {
                    summary.taskCompletedCount++
                } else if (row[ShiftTasksTable.required]) {
                    summary.requiredTaskIncompleteCount++
                }
            }

        ShiftPatrolsTable
            .selectAll()
            .where {
                (ShiftPatrolsTable.companyId eq companyId) and
                        (ShiftPatrolsTable.shiftId inList shiftIds)
            }
            .forEach { row ->
                val summary = summaries.getValue(row[ShiftPatrolsTable.shiftId])
                summary.patrolTotalCount++
                if (row[ShiftPatrolsTable.status] == ShiftPatrolStatus.COMPLETED.name) {
                    summary.patrolCompletedCount++
                }
            }

        DarEntriesTable
            .selectAll()
            .where {
                (DarEntriesTable.companyId eq companyId) and
                        (DarEntriesTable.shiftId inList shiftIds)
            }
            .forEach { row ->
                summaries.getValue(row[DarEntriesTable.shiftId]).darCount++
            }

        IncidentReportsTable
            .selectAll()
            .where {
                (IncidentReportsTable.companyId eq companyId) and
                        (IncidentReportsTable.shiftId inList shiftIds)
            }
            .forEach { row ->
                val summary = summaries.getValue(row[IncidentReportsTable.shiftId])
                val severity = IncidentSeverity.valueOf(row[IncidentReportsTable.severity])
                summary.incidentCount++
                if (
                    summary.highestIncidentSeverity == null ||
                    severity.ordinal > summary.highestIncidentSeverity!!.ordinal
                ) {
                    summary.highestIncidentSeverity = severity
                }
            }

        summaries.mapValues { (_, summary) ->
            ShiftActivityOperationalSummary(
                taskCompletedCount = summary.taskCompletedCount,
                taskTotalCount = summary.taskTotalCount,
                requiredTaskIncompleteCount = summary.requiredTaskIncompleteCount,
                patrolCompletedCount = summary.patrolCompletedCount,
                patrolTotalCount = summary.patrolTotalCount,
                darCount = summary.darCount,
                incidentCount = summary.incidentCount,
                highestIncidentSeverity = summary.highestIncidentSeverity,
            )
        }
    }

    /**
     * Builds the data needed by the detail Overview and consolidated timeline.
     *
     * Everything is read from the existing operational tables. The returned
     * events are normalized in memory and sorted by timestamp by the service.
     */
    internal suspend fun findDetailProjection(
        companyId: UUID,
        shiftId: UUID,
    ): ShiftActivityDetailProjection = dbQuery {
        val now = Instant.now()
        val timeline = mutableListOf<ShiftActivityTimelineRecord>()

        // Breaks -------------------------------------------------------------
        val breaks = ShiftBreaksTable
            .selectAll()
            .where { ShiftBreaksTable.shiftId eq shiftId }
            .toList()

        val breakTypeIds = breaks
            .map { it[ShiftBreaksTable.breakTypeId] }
            .distinct()

        val breakTypeNames = if (breakTypeIds.isEmpty()) {
            emptyMap()
        } else {
            BreakTypesTable
                .selectAll()
                .where {
                    (BreakTypesTable.companyId eq companyId) and
                            (BreakTypesTable.id inList breakTypeIds)
                }
                .associate {
                    it[BreakTypesTable.id] to it[BreakTypesTable.name]
                }
        }

        var actualBreakMinutes = 0L

        breaks.forEach { row ->
            val breakId = row[ShiftBreaksTable.id]
            val breakName = breakTypeNames[row[ShiftBreaksTable.breakTypeId]] ?: "Break"
            val clockIn = row[ShiftBreaksTable.employeeClockInUtc]?.toInstant()
            val clockOut = row[ShiftBreaksTable.employeeClockOutUtc]?.toInstant()

            if (clockIn != null) {
                timeline += ShiftActivityTimelineRecord(
                    type = ShiftActivityTimelineType.BREAK_IN,
                    occurredAt = clockIn,
                    title = "$breakName started",
                    entityId = breakId.toString(),
                )

                val effectiveEnd = clockOut ?: now
                if (!effectiveEnd.isBefore(clockIn)) {
                    actualBreakMinutes += Duration.between(clockIn, effectiveEnd).toMinutes()
                }
            }

            if (clockOut != null) {
                timeline += ShiftActivityTimelineRecord(
                    type = ShiftActivityTimelineType.BREAK_OUT,
                    occurredAt = clockOut,
                    title = "$breakName ended",
                    entityId = breakId.toString(),
                )
            }
        }

        // Post Orders --------------------------------------------------------
        val acknowledgementRows = PostOrderAcknowledgementsTable
            .selectAll()
            .where { PostOrderAcknowledgementsTable.shiftId eq shiftId }
            .toList()

        val versionIds = acknowledgementRows
            .map { it[PostOrderAcknowledgementsTable.postOrderVersionId] }
            .distinct()

        val versions = if (versionIds.isEmpty()) {
            emptyMap()
        } else {
            PostOrderVersionsTable
                .selectAll()
                .where { PostOrderVersionsTable.id inList versionIds }
                .associateBy { it[PostOrderVersionsTable.id] }
        }

        val postOrderIds = versions.values
            .map { it[PostOrderVersionsTable.postOrderId] }
            .distinct()

        val postOrders = if (postOrderIds.isEmpty()) {
            emptyMap()
        } else {
            PostOrdersTable
                .selectAll()
                .where {
                    (PostOrdersTable.companyId eq companyId) and
                            (PostOrdersTable.id inList postOrderIds)
                }
                .associateBy { it[PostOrdersTable.id] }
        }

        val postOrderAcknowledgements = acknowledgementRows.mapNotNull { acknowledgement ->
            val versionId = acknowledgement[PostOrderAcknowledgementsTable.postOrderVersionId]
            val version = versions[versionId] ?: return@mapNotNull null
            val postOrderId = version[PostOrderVersionsTable.postOrderId]
            val postOrder = postOrders[postOrderId] ?: return@mapNotNull null
            val acknowledgedAt = acknowledgement[PostOrderAcknowledgementsTable.acknowledgedAt].toInstant()
            val title = postOrder[PostOrdersTable.title]
            val versionNumber = version[PostOrderVersionsTable.versionNumber]

            timeline += ShiftActivityTimelineRecord(
                type = ShiftActivityTimelineType.POST_ORDER_ACKNOWLEDGED,
                occurredAt = acknowledgedAt,
                title = "Post Orders acknowledged",
                description = "$title · v$versionNumber",
                entityId = postOrderId.toString(),
            )

            ShiftActivityPostOrderAcknowledgementRecord(
                postOrderId = postOrderId.toString(),
                postOrderTitle = title,
                versionId = versionId.toString(),
                versionNumber = versionNumber,
                acknowledgedAt = acknowledgedAt,
            )
        }

        // Tasks --------------------------------------------------------------
        ShiftTasksTable
            .selectAll()
            .where {
                (ShiftTasksTable.companyId eq companyId) and
                        (ShiftTasksTable.shiftId eq shiftId)
            }
            .forEach { row ->
                val completedAt = row[ShiftTasksTable.completedAt]?.toInstant()
                    ?: return@forEach

                timeline += ShiftActivityTimelineRecord(
                    type = ShiftActivityTimelineType.TASK_COMPLETED,
                    occurredAt = completedAt,
                    title = "Task completed",
                    description = row[ShiftTasksTable.title],
                    entityId = row[ShiftTasksTable.id].toString(),
                )
            }

        // Patrols + checkpoints ---------------------------------------------
        val patrolRows = ShiftPatrolsTable
            .selectAll()
            .where {
                (ShiftPatrolsTable.companyId eq companyId) and
                        (ShiftPatrolsTable.shiftId eq shiftId)
            }
            .toList()

        val patrolNames = patrolRows.associate {
            it[ShiftPatrolsTable.id] to it[ShiftPatrolsTable.name]
        }

        patrolRows.forEach { row ->
            val patrolId = row[ShiftPatrolsTable.id]
            val patrolName = row[ShiftPatrolsTable.name]

            row[ShiftPatrolsTable.startedAt]?.toInstant()?.let { startedAt ->
                timeline += ShiftActivityTimelineRecord(
                    type = ShiftActivityTimelineType.PATROL_STARTED,
                    occurredAt = startedAt,
                    title = "Patrol started",
                    description = patrolName,
                    entityId = patrolId.toString(),
                )
            }

            row[ShiftPatrolsTable.completedAt]?.toInstant()?.let { completedAt ->
                timeline += ShiftActivityTimelineRecord(
                    type = ShiftActivityTimelineType.PATROL_COMPLETED,
                    occurredAt = completedAt,
                    title = "Patrol completed",
                    description = patrolName,
                    entityId = patrolId.toString(),
                )
            }
        }

        if (patrolNames.isNotEmpty()) {
            ShiftPatrolCheckpointsTable
                .selectAll()
                .where {
                    (ShiftPatrolCheckpointsTable.companyId eq companyId) and
                            (ShiftPatrolCheckpointsTable.shiftPatrolId inList patrolNames.keys.toList())
                }
                .forEach { row ->
                    val completedAt = row[ShiftPatrolCheckpointsTable.completedAt]?.toInstant()
                        ?: return@forEach
                    val patrolId = row[ShiftPatrolCheckpointsTable.shiftPatrolId]
                    val patrolName = patrolNames[patrolId]

                    timeline += ShiftActivityTimelineRecord(
                        type = ShiftActivityTimelineType.PATROL_CHECKPOINT_COMPLETED,
                        occurredAt = completedAt,
                        title = "Checkpoint completed",
                        description = listOfNotNull(
                            patrolName,
                            row[ShiftPatrolCheckpointsTable.name],
                        ).joinToString(" · "),
                        entityId = row[ShiftPatrolCheckpointsTable.id].toString(),
                    )
                }
        }

        // DAR ----------------------------------------------------------------
        DarEntriesTable
            .selectAll()
            .where {
                (DarEntriesTable.companyId eq companyId) and
                        (DarEntriesTable.shiftId eq shiftId)
            }
            .forEach { row ->
                timeline += ShiftActivityTimelineRecord(
                    type = ShiftActivityTimelineType.DAR_ENTRY,
                    occurredAt = row[DarEntriesTable.occurredAt].toInstant(),
                    title = "DAR entry",
                    description = row[DarEntriesTable.activityType],
                    entityId = row[DarEntriesTable.id].toString(),
                )
            }

        // Incidents ----------------------------------------------------------
        IncidentReportsTable
            .selectAll()
            .where {
                (IncidentReportsTable.companyId eq companyId) and
                        (IncidentReportsTable.shiftId eq shiftId)
            }
            .forEach { row ->
                val incidentId = row[IncidentReportsTable.id]
                val incidentType = row[IncidentReportsTable.incidentType]
                val severity = row[IncidentReportsTable.severity]

                timeline += ShiftActivityTimelineRecord(
                    type = ShiftActivityTimelineType.INCIDENT_OCCURRED,
                    occurredAt = row[IncidentReportsTable.occurredAt].toInstant(),
                    title = "Incident occurred",
                    description = "$incidentType · $severity",
                    entityId = incidentId.toString(),
                )

                row[IncidentReportsTable.submittedAt]?.toInstant()?.let { submittedAt ->
                    timeline += ShiftActivityTimelineRecord(
                        type = ShiftActivityTimelineType.INCIDENT_SUBMITTED,
                        occurredAt = submittedAt,
                        title = "Incident submitted",
                        description = "$incidentType · $severity",
                        entityId = incidentId.toString(),
                    )
                }
            }

        ShiftActivityDetailProjection(
            breakMinutes = actualBreakMinutes,
            postOrderAcknowledgements = postOrderAcknowledgements,
            timelineEvents = timeline,
        )
    }

    private fun ResultRow.toActivityShift(): Shift =
        Shift(
            id = this[ShiftsTable.id],
            companyId = this[ShiftsTable.companyId],
            branchId = this[ShiftsTable.branchId],
            clientId = this[ShiftsTable.clientId],
            locationId = this[ShiftsTable.locationId],
            siteId = this[ShiftsTable.siteId],
            employeeId = this[ShiftsTable.employeeId],
            shiftSeriesId = this[ShiftsTable.shiftSeriesId],
            startLocalDateTime = this[ShiftsTable.startLocalDateTime],
            endLocalDateTime = this[ShiftsTable.endLocalDateTime],
            employeeClockInUtc = this[ShiftsTable.employeeClockInUtc]?.toInstant(),
            employeeClockOutUtc = this[ShiftsTable.employeeClockOutUtc]?.toInstant(),
            payrollClockInUtc = this[ShiftsTable.payrollClockInUtc]?.toInstant(),
            payrollClockOutUtc = this[ShiftsTable.payrollClockOutUtc]?.toInstant(),
            billingClockInUtc = this[ShiftsTable.billingClockInUtc]?.toInstant(),
            billingClockOutUtc = this[ShiftsTable.billingClockOutUtc]?.toInstant(),
            billableOt = this[ShiftsTable.billableOt],
            billableOnly = this[ShiftsTable.billableOnly],
            publicationStatus = ShiftPublicationStatus.valueOf(this[ShiftsTable.publicationStatus]),
            lifecycleStatus = ShiftLifecycleStatus.valueOf(this[ShiftsTable.lifecycleStatus]),
            notes = this[ShiftsTable.notes],
            version = this[ShiftsTable.version],
            createdByEmployeeId = this[ShiftsTable.createdByEmployeeId],
            updatedByEmployeeId = this[ShiftsTable.updatedByEmployeeId],
            publishedByEmployeeId = this[ShiftsTable.publishedByEmployeeId],
            publishedAt = this[ShiftsTable.publishedAt]?.toInstant(),
            employeeConfirmedAt = this[ShiftsTable.employeeConfirmedAt]?.toInstant(),
            employeeConfirmedVersion = this[ShiftsTable.employeeConfirmedVersion],
            cancelledAt = this[ShiftsTable.cancelledAt]?.toInstant(),
            createdAt = this[ShiftsTable.createdAt].toInstant(),
            updatedAt = this[ShiftsTable.updatedAt].toInstant(),
        )
}
