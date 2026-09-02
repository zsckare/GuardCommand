package com.modules.operations.shiftactivity

import com.database.dbQuery
import com.modules.dar.DarEntriesTable
import com.modules.dar.DarEntryAttachmentsTable
import com.modules.incidents.IncidentReportAttachmentsTable
import com.modules.incidents.IncidentReportsTable
import com.modules.incidents.IncidentSeverity
import com.modules.executionevidence.ShiftPatrolCheckpointAttachmentsTable
import com.modules.executionevidence.ShiftTaskAttachmentsTable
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
            // Cancelled shifts stay hidden unless the caller explicitly requests them.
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


    /** Loads DAR entries and their evidence for the administrative DAR tab. */
    internal suspend fun findDarEntries(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftActivityDarEntryRecord> = dbQuery {
        val entries = DarEntriesTable
            .selectAll()
            .where {
                (DarEntriesTable.companyId eq companyId) and
                        (DarEntriesTable.shiftId eq shiftId)
            }
            .map { row ->
                ShiftActivityDarEntryRecord(
                    id = row[DarEntriesTable.id].toString(),
                    activityType = row[DarEntriesTable.activityType],
                    priority = row[DarEntriesTable.priority],
                    occurredAt = row[DarEntriesTable.occurredAt].toInstant(),
                    notes = row[DarEntriesTable.notes],
                    createdAt = row[DarEntriesTable.createdAt].toInstant(),
                    updatedAt = row[DarEntriesTable.updatedAt].toInstant(),
                    attachments = emptyList(),
                )
            }
            .sortedByDescending { it.occurredAt }

        if (entries.isEmpty()) return@dbQuery emptyList()

        val attachmentsByEntry = DarEntryAttachmentsTable
            .selectAll()
            .where {
                (DarEntryAttachmentsTable.companyId eq companyId) and
                        (DarEntryAttachmentsTable.shiftId eq shiftId)
            }
            .map { row ->
                row[DarEntryAttachmentsTable.darEntryId].toString() to
                        ShiftActivityDarAttachmentRecord(
                            id = row[DarEntryAttachmentsTable.id].toString(),
                            attachmentType = row[DarEntryAttachmentsTable.attachmentType],
                            originalFileName = row[DarEntryAttachmentsTable.originalFileName],
                            mimeType = row[DarEntryAttachmentsTable.mimeType],
                            fileSizeBytes = row[DarEntryAttachmentsTable.fileSizeBytes],
                            createdAt = row[DarEntryAttachmentsTable.createdAt].toInstant(),
                        )
            }
            .groupBy({ it.first }, { it.second })

        entries.map { entry ->
            entry.copy(attachments = attachmentsByEntry[entry.id].orEmpty())
        }
    }

    /** Finds one DAR attachment while preserving company + Shift isolation. */
    internal suspend fun findDarAttachment(
        companyId: UUID,
        shiftId: UUID,
        attachmentId: UUID,
    ): ShiftActivityAttachmentFileRecord? = dbQuery {
        DarEntryAttachmentsTable
            .selectAll()
            .where {
                (DarEntryAttachmentsTable.companyId eq companyId) and
                        (DarEntryAttachmentsTable.shiftId eq shiftId) and
                        (DarEntryAttachmentsTable.id eq attachmentId)
            }
            .singleOrNull()
            ?.let { row ->
                ShiftActivityAttachmentFileRecord(
                    originalFileName = row[DarEntryAttachmentsTable.originalFileName],
                    mimeType = row[DarEntryAttachmentsTable.mimeType],
                    storageKey = row[DarEntryAttachmentsTable.storageKey],
                )
            }
    }

    /** Finds one Incident attachment while preserving company + Shift isolation. */
    internal suspend fun findIncidentAttachment(
        companyId: UUID,
        shiftId: UUID,
        attachmentId: UUID,
    ): ShiftActivityAttachmentFileRecord? = dbQuery {
        IncidentReportAttachmentsTable
            .selectAll()
            .where {
                (IncidentReportAttachmentsTable.companyId eq companyId) and
                        (IncidentReportAttachmentsTable.shiftId eq shiftId) and
                        (IncidentReportAttachmentsTable.id eq attachmentId)
            }
            .singleOrNull()
            ?.let { row ->
                ShiftActivityAttachmentFileRecord(
                    originalFileName = row[IncidentReportAttachmentsTable.originalFileName],
                    mimeType = row[IncidentReportAttachmentsTable.mimeType],
                    storageKey = row[IncidentReportAttachmentsTable.storageKey],
                )
            }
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



    /** Returns read-only Incident reports for one Shift. */
    suspend fun findIncidents(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftActivityIncident> = dbQuery {
        val reports = IncidentReportsTable
            .selectAll()
            .where {
                (IncidentReportsTable.companyId eq companyId) and
                        (IncidentReportsTable.shiftId eq shiftId)
            }
            .map { row ->
                ShiftActivityIncident(
                    id = row[IncidentReportsTable.id].toString(),
                    incidentType = row[IncidentReportsTable.incidentType],
                    severity = row[IncidentReportsTable.severity],
                    status = row[IncidentReportsTable.status],
                    occurredAtUtc = row[IncidentReportsTable.occurredAt].toInstant().toString(),
                    locationDetails = row[IncidentReportsTable.locationDetails],
                    personsInvolved = row[IncidentReportsTable.personsInvolved],
                    description = row[IncidentReportsTable.description],
                    actionTaken = row[IncidentReportsTable.actionTaken],
                    submittedAtUtc = row[IncidentReportsTable.submittedAt]?.toInstant()?.toString(),
                    attachments = emptyList(),
                )
            }
            .sortedByDescending { it.occurredAtUtc }

        if (reports.isEmpty()) return@dbQuery emptyList()

        val attachmentsByReport = IncidentReportAttachmentsTable
            .selectAll()
            .where {
                (IncidentReportAttachmentsTable.companyId eq companyId) and
                        (IncidentReportAttachmentsTable.shiftId eq shiftId)
            }
            .map { row ->
                row[IncidentReportAttachmentsTable.incidentReportId].toString() to
                        ShiftActivityIncidentAttachment(
                            id = row[IncidentReportAttachmentsTable.id].toString(),
                            attachmentType = row[IncidentReportAttachmentsTable.attachmentType],
                            originalFileName = row[IncidentReportAttachmentsTable.originalFileName],
                            mimeType = row[IncidentReportAttachmentsTable.mimeType],
                            fileSizeBytes = row[IncidentReportAttachmentsTable.fileSizeBytes],
                            createdAtUtc = row[IncidentReportAttachmentsTable.createdAt].toInstant().toString(),
                        )
            }
            .groupBy({ it.first }, { it.second })

        reports.map { report ->
            report.copy(attachments = attachmentsByReport[report.id].orEmpty())
        }
    }

    /** Returns Patrols with their checkpoint snapshots for one Shift. */
    suspend fun findPatrols(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftActivityPatrol> = dbQuery {
        val patrolRows = ShiftPatrolsTable
            .selectAll()
            .where {
                (ShiftPatrolsTable.companyId eq companyId) and
                        (ShiftPatrolsTable.shiftId eq shiftId)
            }
            .toList()

        if (patrolRows.isEmpty()) return@dbQuery emptyList()

        val patrolIds = patrolRows.map { it[ShiftPatrolsTable.id] }

        val checkpointRows = ShiftPatrolCheckpointsTable
            .selectAll()
            .where {
                (ShiftPatrolCheckpointsTable.companyId eq companyId) and
                        (ShiftPatrolCheckpointsTable.shiftPatrolId inList patrolIds)
            }
            .toList()

        val checkpointIds = checkpointRows.map { it[ShiftPatrolCheckpointsTable.id] }

        val attachmentsByCheckpoint =
            if (checkpointIds.isEmpty()) {
                emptyMap()
            } else {
                ShiftPatrolCheckpointAttachmentsTable
                    .selectAll()
                    .where {
                        (ShiftPatrolCheckpointAttachmentsTable.companyId eq companyId) and
                                (ShiftPatrolCheckpointAttachmentsTable.shiftId eq shiftId) and
                                (ShiftPatrolCheckpointAttachmentsTable.checkpointId inList checkpointIds)
                    }
                    .map { row ->
                        row[ShiftPatrolCheckpointAttachmentsTable.checkpointId] to
                                ShiftActivityExecutionAttachment(
                                    id = row[ShiftPatrolCheckpointAttachmentsTable.id].toString(),
                                    originalFileName = row[ShiftPatrolCheckpointAttachmentsTable.originalFileName],
                                    mimeType = row[ShiftPatrolCheckpointAttachmentsTable.mimeType],
                                    fileSizeBytes = row[ShiftPatrolCheckpointAttachmentsTable.fileSizeBytes],
                                    createdByEmployeeId = row[ShiftPatrolCheckpointAttachmentsTable.createdByEmployeeId].toString(),
                                    createdAtUtc = row[ShiftPatrolCheckpointAttachmentsTable.createdAt].toInstant().toString(),
                                )
                    }
                    .groupBy({ it.first }, { it.second })
            }

        val checkpointsByPatrol = checkpointRows
            .map { row ->
                val checkpointId = row[ShiftPatrolCheckpointsTable.id]
                row[ShiftPatrolCheckpointsTable.shiftPatrolId] to
                        ShiftActivityPatrolCheckpoint(
                            id = checkpointId.toString(),
                            name = row[ShiftPatrolCheckpointsTable.name],
                            instructions = row[ShiftPatrolCheckpointsTable.instructions],
                            sortOrder = row[ShiftPatrolCheckpointsTable.sortOrder],
                            required = row[ShiftPatrolCheckpointsTable.required],
                            requireNote = row[ShiftPatrolCheckpointsTable.requireNote],
                            requirePhoto = row[ShiftPatrolCheckpointsTable.requirePhoto],
                            requireGps = row[ShiftPatrolCheckpointsTable.requireGps],
                            status = row[ShiftPatrolCheckpointsTable.status],
                            completedAtUtc = row[ShiftPatrolCheckpointsTable.completedAt]?.toInstant()?.toString(),
                            completionNote = row[ShiftPatrolCheckpointsTable.completionNote],
                            completionLatitude = row[ShiftPatrolCheckpointsTable.completionLatitude],
                            completionLongitude = row[ShiftPatrolCheckpointsTable.completionLongitude],
                            attachments = attachmentsByCheckpoint[checkpointId].orEmpty(),
                        )
            }
            .groupBy({ it.first }, { it.second })

        patrolRows.map { row ->
            val id = row[ShiftPatrolsTable.id]
            ShiftActivityPatrol(
                id = id.toString(),
                name = row[ShiftPatrolsTable.name],
                description = row[ShiftPatrolsTable.description],
                scheduledAtUtc = row[ShiftPatrolsTable.scheduledAt]?.toInstant()?.toString(),
                status = row[ShiftPatrolsTable.status],
                startedAtUtc = row[ShiftPatrolsTable.startedAt]?.toInstant()?.toString(),
                completedAtUtc = row[ShiftPatrolsTable.completedAt]?.toInstant()?.toString(),
                assignedAtUtc = row[ShiftPatrolsTable.assignedAt].toInstant().toString(),
                checkpoints = checkpointsByPatrol[id].orEmpty().sortedBy { it.sortOrder },
            )
        }.sortedWith(
            compareBy<ShiftActivityPatrol> { it.scheduledAtUtc ?: it.assignedAtUtc }
                .thenBy { it.name }
        )
    }

    /** Returns Tasks assigned to one Shift, including execution evidence. */
    suspend fun findTasks(
        companyId: UUID,
        shiftId: UUID,
    ): List<ShiftActivityTask> = dbQuery {
        val taskRows = ShiftTasksTable
            .selectAll()
            .where {
                (ShiftTasksTable.companyId eq companyId) and
                        (ShiftTasksTable.shiftId eq shiftId)
            }
            .toList()

        if (taskRows.isEmpty()) return@dbQuery emptyList()

        val taskIds = taskRows.map { it[ShiftTasksTable.id] }
        val attachmentsByTask = ShiftTaskAttachmentsTable
            .selectAll()
            .where {
                (ShiftTaskAttachmentsTable.companyId eq companyId) and
                        (ShiftTaskAttachmentsTable.shiftId eq shiftId) and
                        (ShiftTaskAttachmentsTable.shiftTaskId inList taskIds)
            }
            .map { row ->
                row[ShiftTaskAttachmentsTable.shiftTaskId] to
                        ShiftActivityExecutionAttachment(
                            id = row[ShiftTaskAttachmentsTable.id].toString(),
                            originalFileName = row[ShiftTaskAttachmentsTable.originalFileName],
                            mimeType = row[ShiftTaskAttachmentsTable.mimeType],
                            fileSizeBytes = row[ShiftTaskAttachmentsTable.fileSizeBytes],
                            createdByEmployeeId = row[ShiftTaskAttachmentsTable.createdByEmployeeId].toString(),
                            createdAtUtc = row[ShiftTaskAttachmentsTable.createdAt].toInstant().toString(),
                        )
            }
            .groupBy({ it.first }, { it.second })

        taskRows.map { row ->
            val taskId = row[ShiftTasksTable.id]
            ShiftActivityTask(
                id = taskId.toString(),
                title = row[ShiftTasksTable.title],
                instructions = row[ShiftTasksTable.instructions],
                sortOrder = row[ShiftTasksTable.sortOrder],
                dueAtUtc = row[ShiftTasksTable.dueAt]?.toInstant()?.toString(),
                required = row[ShiftTasksTable.required],
                requireNote = row[ShiftTasksTable.requireNote],
                requirePhoto = row[ShiftTasksTable.requirePhoto],
                requireGps = row[ShiftTasksTable.requireGps],
                status = row[ShiftTasksTable.status],
                completedAtUtc = row[ShiftTasksTable.completedAt]?.toInstant()?.toString(),
                completedByEmployeeId = row[ShiftTasksTable.completedByEmployeeId]?.toString(),
                completionNote = row[ShiftTasksTable.completionNote],
                completionLatitude = row[ShiftTasksTable.completionLatitude],
                completionLongitude = row[ShiftTasksTable.completionLongitude],
                attachments = attachmentsByTask[taskId].orEmpty(),
            )
        }.sortedWith(compareBy<ShiftActivityTask> { it.sortOrder }.thenBy { it.title })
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
