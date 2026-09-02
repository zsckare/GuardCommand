package com.modules.operations.shiftactivity

import net.sf.jasperreports.engine.JRException
import net.sf.jasperreports.engine.JasperCompileManager
import net.sf.jasperreports.engine.JasperExportManager
import net.sf.jasperreports.engine.JasperFillManager
import net.sf.jasperreports.engine.JasperReport
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

/**
 * JasperReports adapter for Shift Activity exports.
 * Adaptador JasperReports para las exportaciones de Shift Activity.
 *
 * JRXML sources are compiled with the JasperReports version used by the
 * backend and cached for the lifetime of the application process.
 * Los JRXML se compilan con la misma versión de JasperReports del backend y
 * se mantienen en caché durante la vida del proceso.
 */
class ShiftActivityJasperReportService {

    fun generateDarReport(
        detail: ShiftActivityDetail,
        entries: List<ShiftActivityDarEntry>,
        attachmentBytes: Map<String, ByteArray>,
    ): ByteArray {
        val rows = entries.flatMap { entry ->
            if (entry.attachments.isEmpty()) {
                listOf(DarReportRow.from(entry))
            } else {
                entry.attachments.map { attachment ->
                    DarReportRow.from(
                        entry = entry,
                        attachment = attachment,
                        imageBytes = attachmentBytes[attachment.id],
                    )
                }
            }
        }

        return generatePdf(
            reportName = DAR_REPORT,
            parameters = buildCommonParameters("Daily Activity Report", detail),
            data = rows,
        )
    }

    fun generateIncidentReport(
        detail: ShiftActivityDetail,
        incidents: List<ShiftActivityIncident>,
        attachmentBytes: Map<String, ByteArray>,
    ): ByteArray {
        val rows = incidents.flatMap { incident ->
            if (incident.attachments.isEmpty()) {
                listOf(IncidentReportRow.from(incident))
            } else {
                incident.attachments.map { attachment ->
                    IncidentReportRow.from(
                        incident = incident,
                        attachment = attachment,
                        imageBytes = attachmentBytes[attachment.id],
                    )
                }
            }
        }

        return generatePdf(
            reportName = INCIDENT_REPORT,
            parameters = buildCommonParameters("Incident Report", detail),
            data = rows,
        )
    }

    /** Generates the complete Patrol execution report, including photos. */
    /** Genera el reporte completo de Patrols, incluyendo fotografías. */
    fun generatePatrolReport(
        detail: ShiftActivityDetail,
        patrols: List<ShiftActivityPatrol>,
        attachmentBytes: Map<String, ByteArray>,
    ): ByteArray {
        val rows = patrols.flatMap { patrol ->
            if (patrol.checkpoints.isEmpty()) {
                listOf(PatrolReportRow.from(patrol = patrol))
            } else {
                patrol.checkpoints.flatMap { checkpoint ->
                    if (checkpoint.attachments.isEmpty()) {
                        listOf(
                            PatrolReportRow.from(
                                patrol = patrol,
                                checkpoint = checkpoint,
                            )
                        )
                    } else {
                        checkpoint.attachments.map { attachment ->
                            PatrolReportRow.from(
                                patrol = patrol,
                                checkpoint = checkpoint,
                                attachment = attachment,
                                imageBytes = attachmentBytes[attachment.id],
                            )
                        }
                    }
                }
            }
        }

        return generatePdf(
            reportName = PATROL_REPORT,
            parameters = buildCommonParameters("Patrol Activity Report", detail),
            data = rows,
        )
    }

    /** Generates the complete Task execution report, including photos. */
    /** Genera el reporte completo de Tasks, incluyendo fotografías. */
    fun generateTaskReport(
        detail: ShiftActivityDetail,
        tasks: List<ShiftActivityTask>,
        attachmentBytes: Map<String, ByteArray>,
    ): ByteArray {
        val rows = tasks.flatMap { task ->
            if (task.attachments.isEmpty()) {
                listOf(TaskReportRow.from(task))
            } else {
                task.attachments.map { attachment ->
                    TaskReportRow.from(
                        task = task,
                        attachment = attachment,
                        imageBytes = attachmentBytes[attachment.id],
                    )
                }
            }
        }

        return generatePdf(
            reportName = TASK_REPORT,
            parameters = buildCommonParameters("Task Activity Report", detail),
            data = rows,
        )
    }

    /**
     * Generates one complete operational Shift dossier.
     * Genera un expediente operacional completo de un Shift.
     */
    fun generateOverviewReport(
        detail: ShiftActivityDetail,
        tasks: List<ShiftActivityTask>,
        patrols: List<ShiftActivityPatrol>,
        darEntries: List<ShiftActivityDarEntry>,
        incidents: List<ShiftActivityIncident>,
        attachmentBytes: Map<String, ByteArray>,
    ): ByteArray {
        val rows = buildList {
            add(
                OverviewReportRow.simple(
                    sectionOrder = 1,
                    section = "SHIFT SUMMARY",
                    itemId = "attendance",
                    title = "Attendance & Hours",
                    status = humanize(detail.lifecycleStatus.name),
                    primaryMeta = "Scheduled ${formatMinutes(detail.attendance.scheduledMinutes)}",
                    secondaryMeta = "Worked ${detail.attendance.workedMinutes?.let(::formatMinutes) ?: "In progress"}",
                    body = "On-site: ${detail.attendance.onSiteMinutes?.let(::formatMinutes) ?: "In progress"} • Breaks: ${formatMinutes(detail.attendance.breakMinutes)}",
                    detailLeft = "Tasks ${detail.taskCompletedCount}/${detail.taskTotalCount}",
                    detailRight = "Patrols ${detail.patrolCompletedCount}/${detail.patrolTotalCount}",
                )
            )

            detail.postOrderAcknowledgements.forEach { acknowledgement ->
                add(
                    OverviewReportRow.simple(
                        sectionOrder = 2,
                        section = "POST ORDERS",
                        itemId = "post-order-${acknowledgement.versionId}",
                        title = acknowledgement.postOrderTitle,
                        status = "Acknowledged",
                        primaryMeta = "Version ${acknowledgement.versionNumber}",
                        secondaryMeta = formatUtc(acknowledgement.acknowledgedAtUtc),
                        body = "Post Order acknowledged by the assigned guard.",
                    )
                )
            }

            tasks.forEach { task ->
                val base = OverviewReportRow.fromTask(task)
                if (task.attachments.isEmpty()) {
                    add(base)
                } else {
                    task.attachments.forEach { attachment ->
                        add(base.withAttachment(attachment, attachmentBytes[attachment.id]))
                    }
                }
            }

            patrols.forEach { patrol ->
                if (patrol.checkpoints.isEmpty()) {
                    add(OverviewReportRow.fromPatrol(patrol))
                } else {
                    patrol.checkpoints.forEach { checkpoint ->
                        val base = OverviewReportRow.fromCheckpoint(patrol, checkpoint)
                        if (checkpoint.attachments.isEmpty()) {
                            add(base)
                        } else {
                            checkpoint.attachments.forEach { attachment ->
                                add(base.withAttachment(attachment, attachmentBytes[attachment.id]))
                            }
                        }
                    }
                }
            }

            darEntries.forEach { entry ->
                val base = OverviewReportRow.fromDar(entry)
                if (entry.attachments.isEmpty()) {
                    add(base)
                } else {
                    entry.attachments.forEach { attachment ->
                        add(base.withAttachment(attachment, attachmentBytes[attachment.id]))
                    }
                }
            }

            incidents.forEach { incident ->
                val base = OverviewReportRow.fromIncident(incident)
                if (incident.attachments.isEmpty()) {
                    add(base)
                } else {
                    incident.attachments.forEach { attachment ->
                        add(base.withAttachment(attachment, attachmentBytes[attachment.id]))
                    }
                }
            }

            detail.timeline.forEachIndexed { index, event ->
                add(
                    OverviewReportRow.simple(
                        sectionOrder = 7,
                        section = "TIMELINE",
                        itemId = "timeline-$index-${event.occurredAtUtc}",
                        title = event.title,
                        status = humanize(event.type.name),
                        primaryMeta = formatUtc(event.occurredAtUtc),
                        secondaryMeta = "",
                        body = event.description.orEmpty(),
                    )
                )
            }
        }.sortedWith(
            compareBy<OverviewReportRow> { it.sectionOrder }
                .thenBy { it.itemSort }
                .thenBy { it.title }
        )

        return generatePdf(
            reportName = OVERVIEW_REPORT,
            parameters = buildCommonParameters("Shift Activity Overview", detail),
            data = rows,
        )
    }

    private fun generatePdf(
        reportName: String,
        parameters: Map<String, Any>,
        data: List<Any>,
    ): ByteArray {
        val jasperReport = getCompiledReport(reportName)
        val dataSource = JRBeanCollectionDataSource(data)
        val jasperPrint = JasperFillManager.fillReport(
            jasperReport,
            parameters,
            dataSource,
        )

        return ByteArrayOutputStream().use { output ->
            JasperExportManager.exportReportToPdfStream(jasperPrint, output)
            output.toByteArray()
        }
    }

    private fun getCompiledReport(reportName: String): JasperReport =
        compiledReports.computeIfAbsent(reportName) { resourceName ->
            val reportStream = this::class.java.classLoader
                .getResourceAsStream(resourceName)
                ?: throw JRException("Report couldn't be found: $resourceName")

            reportStream.use { input ->
                JasperCompileManager.compileReport(input)
            }
        }

    /** Common header shared by every Operations PDF. */
    /** Encabezado común compartido por todos los PDFs de Operations. */
    private fun buildCommonParameters(
        reportTitle: String,
        detail: ShiftActivityDetail,
    ): Map<String, Any> = mapOf(
        "ReportTitle" to reportTitle,
        "productName" to "GuardCommand",
        "generatedDate" to "Generated ${formatUtc(Instant.now().toString())}",
        "employeeName" to (detail.employeeName ?: "Unassigned shift"),
        "employeeNumber" to (detail.employeeNumber ?: ""),
        "clientName" to detail.clientName,
        "locationName" to detail.locationName,
        "siteName" to (detail.siteName ?: ""),
        "scheduledStart" to formatLocal(detail.attendance.scheduledStartLocalDateTime),
        "scheduledEnd" to formatLocal(detail.attendance.scheduledEndLocalDateTime),
        "clockIn" to detail.attendance.actualClockInUtc?.let(::formatUtc).orEmpty(),
        "clockOut" to detail.attendance.actualClockOutUtc?.let(::formatUtc).orEmpty(),
        "shiftStatus" to humanize(detail.lifecycleStatus.name),
    )

    data class DarReportRow(
        val entryId: String,
        val activityType: String,
        val priority: String,
        val occurredAt: String,
        val notes: String,
        val attachmentName: String?,
        val attachmentMeta: String?,
        val attachmentImage: InputStream?,
    ) {
        companion object {
            fun from(
                entry: ShiftActivityDarEntry,
                attachment: ShiftActivityDarAttachment? = null,
                imageBytes: ByteArray? = null,
            ) = DarReportRow(
                entryId = entry.id,
                activityType = humanize(entry.activityType),
                priority = humanize(entry.priority),
                occurredAt = formatUtc(entry.occurredAtUtc),
                notes = entry.notes,
                attachmentName = attachment?.originalFileName,
                attachmentMeta = attachment?.let { "${it.mimeType} • ${formatFileSize(it.fileSizeBytes)}" },
                attachmentImage = imageBytes?.let(::ByteArrayInputStream),
            )
        }
    }

    data class IncidentReportRow(
        val incidentId: String,
        val incidentType: String,
        val severity: String,
        val status: String,
        val occurredAt: String,
        val submittedAt: String,
        val locationDetails: String,
        val personsInvolved: String,
        val description: String,
        val actionTaken: String,
        val attachmentName: String?,
        val attachmentMeta: String?,
        val attachmentImage: InputStream?,
    ) {
        companion object {
            fun from(
                incident: ShiftActivityIncident,
                attachment: ShiftActivityIncidentAttachment? = null,
                imageBytes: ByteArray? = null,
            ) = IncidentReportRow(
                incidentId = incident.id,
                incidentType = humanize(incident.incidentType),
                severity = humanize(incident.severity),
                status = humanize(incident.status),
                occurredAt = formatUtc(incident.occurredAtUtc),
                submittedAt = incident.submittedAtUtc?.let(::formatUtc).orEmpty(),
                locationDetails = incident.locationDetails.orEmpty(),
                personsInvolved = incident.personsInvolved.orEmpty(),
                description = incident.description,
                actionTaken = incident.actionTaken.orEmpty(),
                attachmentName = attachment?.originalFileName,
                attachmentMeta = attachment?.let { "${it.mimeType} • ${formatFileSize(it.fileSizeBytes)}" },
                attachmentImage = imageBytes?.let(::ByteArrayInputStream),
            )
        }
    }

    data class TaskReportRow(
        val taskId: String,
        val title: String,
        val instructions: String,
        val status: String,
        val dueAt: String,
        val resolvedAt: String,
        val requiredText: String,
        val requirements: String,
        val completionNote: String,
        val gps: String,
        val attachmentName: String?,
        val attachmentMeta: String?,
        val attachmentImage: InputStream?,
    ) {
        companion object {
            fun from(
                task: ShiftActivityTask,
                attachment: ShiftActivityExecutionAttachment? = null,
                imageBytes: ByteArray? = null,
            ) = TaskReportRow(
                taskId = task.id,
                title = task.title,
                instructions = task.instructions.orEmpty(),
                status = humanize(task.status),
                dueAt = task.dueAtUtc?.let(::formatUtc).orEmpty(),
                resolvedAt = task.completedAtUtc?.let(::formatUtc).orEmpty(),
                requiredText = if (task.required) "Required" else "Optional",
                requirements = executionRequirements(task.requireNote, task.requirePhoto, task.requireGps),
                completionNote = task.completionNote.orEmpty(),
                gps = formatGps(task.completionLatitude, task.completionLongitude),
                attachmentName = attachment?.originalFileName,
                attachmentMeta = attachment?.let { "${it.mimeType} • ${formatFileSize(it.fileSizeBytes)}" },
                attachmentImage = imageBytes?.let(::ByteArrayInputStream),
            )
        }
    }

    data class PatrolReportRow(
        val patrolId: String,
        val patrolName: String,
        val patrolDescription: String,
        val patrolStatus: String,
        val scheduledAt: String,
        val startedAt: String,
        val completedAt: String,
        val checkpointId: String,
        val checkpointName: String,
        val checkpointInstructions: String,
        val checkpointStatus: String,
        val requiredText: String,
        val requirements: String,
        val resolvedAt: String,
        val completionNote: String,
        val gps: String,
        val attachmentName: String?,
        val attachmentMeta: String?,
        val attachmentImage: InputStream?,
    ) {
        companion object {
            fun from(
                patrol: ShiftActivityPatrol,
                checkpoint: ShiftActivityPatrolCheckpoint? = null,
                attachment: ShiftActivityExecutionAttachment? = null,
                imageBytes: ByteArray? = null,
            ) = PatrolReportRow(
                patrolId = patrol.id,
                patrolName = patrol.name,
                patrolDescription = patrol.description.orEmpty(),
                patrolStatus = humanize(patrol.status),
                scheduledAt = patrol.scheduledAtUtc?.let(::formatUtc).orEmpty(),
                startedAt = patrol.startedAtUtc?.let(::formatUtc).orEmpty(),
                completedAt = patrol.completedAtUtc?.let(::formatUtc).orEmpty(),
                checkpointId = checkpoint?.id ?: "${patrol.id}-none",
                checkpointName = checkpoint?.name ?: "No checkpoints",
                checkpointInstructions = checkpoint?.instructions.orEmpty(),
                checkpointStatus = checkpoint?.status?.let(::humanize).orEmpty(),
                requiredText = when {
                    checkpoint == null -> ""
                    checkpoint.required -> "Required"
                    else -> "Optional"
                },
                requirements = checkpoint?.let {
                    executionRequirements(it.requireNote, it.requirePhoto, it.requireGps)
                }.orEmpty(),
                resolvedAt = checkpoint?.completedAtUtc?.let(::formatUtc).orEmpty(),
                completionNote = checkpoint?.completionNote.orEmpty(),
                gps = checkpoint?.let { formatGps(it.completionLatitude, it.completionLongitude) }.orEmpty(),
                attachmentName = attachment?.originalFileName,
                attachmentMeta = attachment?.let { "${it.mimeType} • ${formatFileSize(it.fileSizeBytes)}" },
                attachmentImage = imageBytes?.let(::ByteArrayInputStream),
            )
        }
    }

    data class OverviewReportRow(
        val sectionOrder: Int,
        val section: String,
        val itemSort: String,
        val itemId: String,
        val title: String,
        val status: String,
        val primaryMeta: String,
        val secondaryMeta: String,
        val body: String,
        val detailLeft: String,
        val detailRight: String,
        val attachmentName: String?,
        val attachmentMeta: String?,
        val attachmentImage: InputStream?,
    ) {
        fun withAttachment(
            attachment: ShiftActivityExecutionAttachment,
            imageBytes: ByteArray?,
        ) = copy(
            attachmentName = attachment.originalFileName,
            attachmentMeta = "${attachment.mimeType} • ${formatFileSize(attachment.fileSizeBytes)}",
            attachmentImage = imageBytes?.let(::ByteArrayInputStream),
        )

        fun withAttachment(
            attachment: ShiftActivityDarAttachment,
            imageBytes: ByteArray?,
        ) = copy(
            attachmentName = attachment.originalFileName,
            attachmentMeta = "${attachment.mimeType} • ${formatFileSize(attachment.fileSizeBytes)}",
            attachmentImage = imageBytes?.let(::ByteArrayInputStream),
        )

        fun withAttachment(
            attachment: ShiftActivityIncidentAttachment,
            imageBytes: ByteArray?,
        ) = copy(
            attachmentName = attachment.originalFileName,
            attachmentMeta = "${attachment.mimeType} • ${formatFileSize(attachment.fileSizeBytes)}",
            attachmentImage = imageBytes?.let(::ByteArrayInputStream),
        )

        companion object {
            fun simple(
                sectionOrder: Int,
                section: String,
                itemId: String,
                title: String,
                status: String,
                primaryMeta: String,
                secondaryMeta: String,
                body: String,
                detailLeft: String = "",
                detailRight: String = "",
                itemSort: String = itemId,
            ) = OverviewReportRow(
                sectionOrder = sectionOrder,
                section = section,
                itemSort = itemSort,
                itemId = itemId,
                title = title,
                status = status,
                primaryMeta = primaryMeta,
                secondaryMeta = secondaryMeta,
                body = body,
                detailLeft = detailLeft,
                detailRight = detailRight,
                attachmentName = null,
                attachmentMeta = null,
                attachmentImage = null,
            )

            fun fromTask(task: ShiftActivityTask) = simple(
                sectionOrder = 3,
                section = "TASKS",
                itemId = "task-${task.id}",
                itemSort = "%06d".format(task.sortOrder),
                title = task.title,
                status = humanize(task.status),
                primaryMeta = task.dueAtUtc?.let { "Due ${formatUtc(it)}" }.orEmpty(),
                secondaryMeta = task.completedAtUtc?.let { "Resolved ${formatUtc(it)}" }.orEmpty(),
                body = listOfNotNull(
                    task.instructions?.takeIf(String::isNotBlank),
                    task.completionNote?.takeIf(String::isNotBlank)?.let { "Note: $it" },
                ).joinToString("\n"),
                detailLeft = if (task.required) "Required" else "Optional",
                detailRight = listOf(
                    executionRequirements(task.requireNote, task.requirePhoto, task.requireGps),
                    formatGps(task.completionLatitude, task.completionLongitude),
                ).filter(String::isNotBlank).joinToString(" • "),
            )

            fun fromPatrol(patrol: ShiftActivityPatrol) = simple(
                sectionOrder = 4,
                section = "PATROLS",
                itemId = "patrol-${patrol.id}",
                itemSort = patrol.scheduledAtUtc ?: patrol.assignedAtUtc,
                title = patrol.name,
                status = humanize(patrol.status),
                primaryMeta = patrol.scheduledAtUtc?.let { "Scheduled ${formatUtc(it)}" }.orEmpty(),
                secondaryMeta = patrol.completedAtUtc?.let { "Completed ${formatUtc(it)}" }.orEmpty(),
                body = patrol.description.orEmpty(),
            )

            fun fromCheckpoint(
                patrol: ShiftActivityPatrol,
                checkpoint: ShiftActivityPatrolCheckpoint,
            ) = simple(
                sectionOrder = 4,
                section = "PATROLS",
                itemId = "checkpoint-${checkpoint.id}",
                itemSort = "${patrol.scheduledAtUtc ?: patrol.assignedAtUtc}-${checkpoint.sortOrder.toString().padStart(6, '0')}",
                title = "${patrol.name} • ${checkpoint.name}",
                status = humanize(checkpoint.status),
                primaryMeta = patrol.scheduledAtUtc?.let { "Patrol ${formatUtc(it)}" }.orEmpty(),
                secondaryMeta = checkpoint.completedAtUtc?.let { "Resolved ${formatUtc(it)}" }.orEmpty(),
                body = listOfNotNull(
                    checkpoint.instructions?.takeIf(String::isNotBlank),
                    checkpoint.completionNote?.takeIf(String::isNotBlank)?.let { "Note / Skip reason: $it" },
                ).joinToString("\n"),
                detailLeft = if (checkpoint.required) "Required" else "Optional",
                detailRight = listOf(
                    executionRequirements(checkpoint.requireNote, checkpoint.requirePhoto, checkpoint.requireGps),
                    formatGps(checkpoint.completionLatitude, checkpoint.completionLongitude),
                ).filter(String::isNotBlank).joinToString(" • "),
            )

            fun fromDar(entry: ShiftActivityDarEntry) = simple(
                sectionOrder = 5,
                section = "DAILY ACTIVITY",
                itemId = "dar-${entry.id}",
                itemSort = entry.occurredAtUtc,
                title = humanize(entry.activityType),
                status = humanize(entry.priority),
                primaryMeta = formatUtc(entry.occurredAtUtc),
                secondaryMeta = "",
                body = entry.notes,
            )

            fun fromIncident(incident: ShiftActivityIncident) = simple(
                sectionOrder = 6,
                section = "INCIDENTS",
                itemId = "incident-${incident.id}",
                itemSort = incident.occurredAtUtc,
                title = humanize(incident.incidentType),
                status = "${humanize(incident.severity)} • ${humanize(incident.status)}",
                primaryMeta = formatUtc(incident.occurredAtUtc),
                secondaryMeta = incident.submittedAtUtc?.let { "Submitted ${formatUtc(it)}" }.orEmpty(),
                body = listOfNotNull(
                    incident.description,
                    incident.actionTaken?.takeIf(String::isNotBlank)?.let { "Action taken: $it" },
                    incident.locationDetails?.takeIf(String::isNotBlank)?.let { "Location: $it" },
                    incident.personsInvolved?.takeIf(String::isNotBlank)?.let { "Persons involved: $it" },
                ).joinToString("\n"),
            )
        }
    }

    companion object {
        private const val DAR_REPORT = "reports/operations/shift_activity_dar.jrxml"
        private const val INCIDENT_REPORT = "reports/operations/shift_activity_incidents.jrxml"
        private const val PATROL_REPORT = "reports/operations/shift_activity_patrols.jrxml"
        private const val TASK_REPORT = "reports/operations/shift_activity_tasks.jrxml"
        private const val OVERVIEW_REPORT = "reports/operations/shift_activity_overview.jrxml"

        private val compiledReports = ConcurrentHashMap<String, JasperReport>()

        private val UTC_FORMATTER = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a 'UTC'")
        private val LOCAL_FORMATTER = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a")

        private fun formatUtc(value: String): String = runCatching {
            Instant.parse(value).atZone(ZoneOffset.UTC).format(UTC_FORMATTER)
        }.getOrElse { value }

        private fun formatLocal(value: String): String = runCatching {
            LocalDateTime.parse(value).format(LOCAL_FORMATTER)
        }.getOrElse { value }

        private fun humanize(value: String): String = value
            .lowercase()
            .split('_')
            .joinToString(" ") { part -> part.replaceFirstChar { it.titlecase() } }

        private fun formatFileSize(bytes: Long): String = when {
            bytes < 1_024 -> "$bytes B"
            bytes < 1_048_576 -> "${bytes / 1_024} KB"
            else -> String.format("%.1f MB", bytes / 1_048_576.0)
        }

        private fun formatMinutes(minutes: Long): String {
            val hours = minutes / 60
            val remaining = minutes % 60
            return when {
                hours > 0 && remaining > 0 -> "${hours}h ${remaining}m"
                hours > 0 -> "${hours}h"
                else -> "${remaining}m"
            }
        }

        private fun executionRequirements(
            requireNote: Boolean,
            requirePhoto: Boolean,
            requireGps: Boolean,
        ): String {
            val requirements = buildList {
                if (requireNote) add("Note")
                if (requirePhoto) add("Photo")
                if (requireGps) add("GPS")
            }
            return if (requirements.isEmpty()) "No execution evidence required" else "Requires ${requirements.joinToString(", ")}"
        }

        private fun formatGps(latitude: Double?, longitude: Double?): String =
            if (latitude != null && longitude != null) {
                "GPS %.6f, %.6f".format(latitude, longitude)
            } else {
                ""
            }
    }
}
