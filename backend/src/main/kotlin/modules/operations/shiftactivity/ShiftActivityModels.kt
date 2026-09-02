package com.modules.operations.shiftactivity

import com.modules.incidents.IncidentSeverity
import com.modules.schedule.shift.ShiftLifecycleStatus
import kotlinx.serialization.Serializable
import java.time.Instant

/**
 * One row in the administrative Shift Activity list.
 *
 * HTTP-facing timestamps are strings on purpose. Domain/repository code keeps
 * java.time types, while the API exposes stable ISO-8601 values that React can
 * consume without custom kotlinx serializers.
 */
@Serializable
data class ShiftActivityItem(
    val shiftId: String,
    val branchId: String,
    val clientId: String,
    val clientName: String,
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,
    val employeeId: String?,
    val employeeNumber: String?,
    val employeeName: String?,
    val startLocalDateTime: String,
    val endLocalDateTime: String,
    val employeeClockInUtc: String?,
    val employeeClockOutUtc: String?,
    val lifecycleStatus: ShiftLifecycleStatus,
    val taskCompletedCount: Int,
    val taskTotalCount: Int,
    val requiredTaskIncompleteCount: Int,
    val patrolCompletedCount: Int,
    val patrolTotalCount: Int,
    val darCount: Int,
    val incidentCount: Int,
    val highestIncidentSeverity: IncidentSeverity?,
    val needsAttention: Boolean,
)

@Serializable
data class ShiftActivityPage(
    val items: List<ShiftActivityItem>,
    val page: Int,
    val pageSize: Int,
    val total: Int,
    val totalPages: Int,
)

/**
 * Attendance numbers shown in Shift Activity Overview.
 *
 * These are operational facts only. They are NOT payroll-approved or billable
 * values; Timesheets will own those decisions later.
 */
@Serializable
data class ShiftActivityAttendance(
    val scheduledStartLocalDateTime: String,
    val scheduledEndLocalDateTime: String,
    val actualClockInUtc: String?,
    val actualClockOutUtc: String?,
    val scheduledMinutes: Long,
    val onSiteMinutes: Long?,
    val breakMinutes: Long,
    val workedMinutes: Long?,
)

/** Current Post Order acknowledgements tied to this Shift. */
@Serializable
data class ShiftActivityPostOrderAcknowledgement(
    val postOrderId: String,
    val postOrderTitle: String,
    val versionId: String,
    val versionNumber: Int,
    val acknowledgedAtUtc: String,
)

@Serializable
enum class ShiftActivityTimelineType {
    CLOCK_IN,
    BREAK_IN,
    BREAK_OUT,
    POST_ORDER_ACKNOWLEDGED,
    TASK_COMPLETED,
    PATROL_STARTED,
    PATROL_CHECKPOINT_COMPLETED,
    PATROL_COMPLETED,
    DAR_ENTRY,
    INCIDENT_OCCURRED,
    INCIDENT_SUBMITTED,
    CLOCK_OUT,
}

/**
 * One normalized event in the consolidated Shift Activity timeline.
 *
 * entityId lets the frontend later navigate to the matching DAR, Incident,
 * Task, Patrol, etc. without creating a duplicated activity-events table.
 */
@Serializable
data class ShiftActivityTimelineItem(
    val type: ShiftActivityTimelineType,
    val occurredAtUtc: String,
    val title: String,
    val description: String? = null,
    val entityId: String? = null,
)


/** Read-only DAR evidence shown inside Shift Activity. */
@Serializable
data class ShiftActivityDarAttachment(
    val id: String,
    val attachmentType: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAtUtc: String,
)

@Serializable
data class ShiftActivityDarEntry(
    val id: String,
    val activityType: String,
    val priority: String,
    val occurredAtUtc: String,
    val notes: String,
    val createdAtUtc: String,
    val updatedAtUtc: String,
    val attachments: List<ShiftActivityDarAttachment>,
)

internal data class ShiftActivityDarAttachmentRecord(
    val id: String,
    val attachmentType: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: Instant,
)

internal data class ShiftActivityDarEntryRecord(
    val id: String,
    val activityType: String,
    val priority: String,
    val occurredAt: Instant,
    val notes: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val attachments: List<ShiftActivityDarAttachmentRecord>,
)



/** Read-only incident evidence shown inside Shift Activity. */
@Serializable
data class ShiftActivityIncidentAttachment(
    val id: String,
    val attachmentType: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAtUtc: String,
)

@Serializable
data class ShiftActivityIncident(
    val id: String,
    val incidentType: String,
    val severity: String,
    val status: String,
    val occurredAtUtc: String,
    val locationDetails: String?,
    val personsInvolved: String?,
    val description: String,
    val actionTaken: String?,
    val submittedAtUtc: String?,
    val attachments: List<ShiftActivityIncidentAttachment>,
)

/** Read-only execution photo shown inside Shift Activity. */
@Serializable
data class ShiftActivityExecutionAttachment(
    val id: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdByEmployeeId: String,
    val createdAtUtc: String,
)

/** Read-only Patrol snapshot shown inside Shift Activity. */
@Serializable
data class ShiftActivityPatrolCheckpoint(
    val id: String,
    val name: String,
    val instructions: String?,
    val sortOrder: Int,
    val required: Boolean,
    val requireNote: Boolean,
    val requirePhoto: Boolean,
    val requireGps: Boolean,
    val status: String,
    val completedAtUtc: String?,
    val completionNote: String?,
    val completionLatitude: Double?,
    val completionLongitude: Double?,
    val attachments: List<ShiftActivityExecutionAttachment>,
)

@Serializable
data class ShiftActivityPatrol(
    val id: String,
    val name: String,
    val description: String?,
    val scheduledAtUtc: String?,
    val status: String,
    val startedAtUtc: String?,
    val completedAtUtc: String?,
    val assignedAtUtc: String,
    val checkpoints: List<ShiftActivityPatrolCheckpoint>,
)

/** Read-only Task snapshot shown inside Shift Activity. */
@Serializable
data class ShiftActivityTask(
    val id: String,
    val title: String,
    val instructions: String?,
    val sortOrder: Int,
    val dueAtUtc: String?,
    val required: Boolean,
    val requireNote: Boolean,
    val requirePhoto: Boolean,
    val requireGps: Boolean,
    val status: String,
    val completedAtUtc: String?,
    val completedByEmployeeId: String?,
    val completionNote: String?,
    val completionLatitude: Double?,
    val completionLongitude: Double?,
    val attachments: List<ShiftActivityExecutionAttachment>,
)


/** Internal file payload used by authenticated Operations attachment routes. */
internal data class ShiftActivityAttachmentFileRecord(
    val originalFileName: String,
    val mimeType: String,
    val storageKey: String,
)

data class ShiftActivityAttachmentContent(
    val originalFileName: String,
    val mimeType: String,
    val bytes: ByteArray,
)


/** Downloadable PDF generated for an authorized Shift Activity report. */
data class ShiftActivityPdfReport(
    val fileName: String,
    val bytes: ByteArray,
)

/** Full administrative read model for one Shift. */
@Serializable
data class ShiftActivityDetail(
    val shiftId: String,
    val branchId: String,
    val clientId: String,
    val clientName: String,
    val locationId: String,
    val locationName: String,
    val siteId: String?,
    val siteName: String?,
    val employeeId: String?,
    val employeeNumber: String?,
    val employeeName: String?,
    val lifecycleStatus: ShiftLifecycleStatus,
    val needsAttention: Boolean,
    val attendance: ShiftActivityAttendance,
    val taskCompletedCount: Int,
    val taskTotalCount: Int,
    val requiredTaskIncompleteCount: Int,
    val patrolCompletedCount: Int,
    val patrolTotalCount: Int,
    val darCount: Int,
    val incidentCount: Int,
    val highestIncidentSeverity: IncidentSeverity?,
    val postOrderAcknowledgements: List<ShiftActivityPostOrderAcknowledgement>,
    val timeline: List<ShiftActivityTimelineItem>,
)

internal data class ShiftActivityOperationalSummary(
    val taskCompletedCount: Int = 0,
    val taskTotalCount: Int = 0,
    val requiredTaskIncompleteCount: Int = 0,
    val patrolCompletedCount: Int = 0,
    val patrolTotalCount: Int = 0,
    val darCount: Int = 0,
    val incidentCount: Int = 0,
    val highestIncidentSeverity: IncidentSeverity? = null,
)

/** Internal repository projection used to build Overview + timeline. */
internal data class ShiftActivityDetailProjection(
    val breakMinutes: Long,
    val postOrderAcknowledgements: List<ShiftActivityPostOrderAcknowledgementRecord>,
    val timelineEvents: List<ShiftActivityTimelineRecord>,
)

internal data class ShiftActivityPostOrderAcknowledgementRecord(
    val postOrderId: String,
    val postOrderTitle: String,
    val versionId: String,
    val versionNumber: Int,
    val acknowledgedAt: Instant,
)

internal data class ShiftActivityTimelineRecord(
    val type: ShiftActivityTimelineType,
    val occurredAt: Instant,
    val title: String,
    val description: String? = null,
    val entityId: String? = null,
)
