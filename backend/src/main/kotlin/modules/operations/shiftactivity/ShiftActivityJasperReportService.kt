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
 *
 * The backend loads the JRXML source from the application classpath and
 * compiles it using the same JasperReports version used by the application.
 *
 * Compiled JasperReport instances are cached in memory so each template is
 * compiled only once during the lifetime of the application process.
 *
 * This avoids compatibility issues when Jaspersoft Studio uses a different
 * JasperReports version than the backend.
 */
class ShiftActivityJasperReportService {

    fun generateDarReport(
        detail: ShiftActivityDetail,
        entries: List<ShiftActivityDarEntry>,
        attachmentBytes: Map<String, ByteArray>,
    ): ByteArray {
        val rows = entries.flatMap { entry ->
            if (entry.attachments.isEmpty()) {
                listOf(
                    DarReportRow.from(entry)
                )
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
            parameters = buildCommonParameters(
                reportTitle = "Daily Activity Report",
                detail = detail,
            ),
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
                listOf(
                    IncidentReportRow.from(incident)
                )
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
            parameters = buildCommonParameters(
                reportTitle = "Incident Report",
                detail = detail,
            ),
            data = rows,
        )
    }

    /**
     * Generates a PDF from a JRXML template.
     *
     * The JRXML is compiled using the JasperReports version available in the
     * backend itself. The compiled JasperReport is cached in memory and reused
     * for subsequent requests.
     */
    private fun generatePdf(
        reportName: String,
        parameters: Map<String, Any>,
        data: List<Any>,
    ): ByteArray {

        val jasperReport =
            getCompiledReport(reportName)

        val dataSource =
            JRBeanCollectionDataSource(data)

        val jasperPrint =
            JasperFillManager.fillReport(
                jasperReport,
                parameters,
                dataSource,
            )

        return ByteArrayOutputStream().use { output ->
            JasperExportManager.exportReportToPdfStream(
                jasperPrint,
                output,
            )

            output.toByteArray()
        }
    }

    /**
     * Returns the compiled version of a JRXML template.
     *
     * Reports are cached by their classpath resource name so compilation only
     * happens once per report while the backend process is running.
     */
    private fun getCompiledReport(
        reportName: String,
    ): JasperReport {

        return compiledReports.computeIfAbsent(
            reportName
        ) { resourceName ->

            val reportStream =
                this::class.java.classLoader
                    .getResourceAsStream(resourceName)
                    ?: throw JRException(
                        "Report couldn't be found: $resourceName"
                    )

            reportStream.use { input ->
                JasperCompileManager.compileReport(input)
            }
        }
    }

    /**
     * Creates the common parameters displayed in the header of both DAR and
     * Incident reports.
     */
    private fun buildCommonParameters(
        reportTitle: String,
        detail: ShiftActivityDetail,
    ): Map<String, Any> = mapOf(
        "ReportTitle" to reportTitle,
        "productName" to "GuardCommand",
        "generatedDate" to
                "Generated ${formatUtc(Instant.now().toString())}",
        "employeeName" to
                (detail.employeeName ?: "Unassigned shift"),
        "employeeNumber" to
                (detail.employeeNumber ?: ""),
        "clientName" to detail.clientName,
        "locationName" to detail.locationName,
        "siteName" to
                (detail.siteName ?: ""),
        "scheduledStart" to
                formatLocal(
                    detail.attendance.scheduledStartLocalDateTime
                ),
        "scheduledEnd" to
                formatLocal(
                    detail.attendance.scheduledEndLocalDateTime
                ),
        "clockIn" to
                detail.attendance.actualClockInUtc
                    ?.let(::formatUtc)
                    .orEmpty(),
        "clockOut" to
                detail.attendance.actualClockOutUtc
                    ?.let(::formatUtc)
                    .orEmpty(),
        "shiftStatus" to
                humanize(detail.lifecycleStatus.name),
    )

    companion object {

        /**
         * JRXML design resources.
         *
         * These files are compiled by the backend using JasperReports 6.16.0.
         * Do not point these constants to .jasper files.
         */
        private const val DAR_REPORT =
            "reports/operations/shift_activity_dar.jrxml"

        private const val INCIDENT_REPORT =
            "reports/operations/shift_activity_incidents.jrxml"

        /**
         * Cache of compiled Jasper templates.
         *
         * ConcurrentHashMap keeps this safe if multiple report requests arrive
         * at the same time.
         */
        private val compiledReports =
            ConcurrentHashMap<String, JasperReport>()

        private val UTC_FORMATTER =
            DateTimeFormatter.ofPattern(
                "MM/dd/yyyy hh:mm a 'UTC'"
            )

        private val LOCAL_FORMATTER =
            DateTimeFormatter.ofPattern(
                "MM/dd/yyyy hh:mm a"
            )

        private fun formatUtc(
            value: String,
        ): String =
            runCatching {
                Instant.parse(value)
                    .atZone(ZoneOffset.UTC)
                    .format(UTC_FORMATTER)
            }.getOrElse {
                value
            }

        private fun formatLocal(
            value: String,
        ): String =
            runCatching {
                LocalDateTime.parse(value)
                    .format(LOCAL_FORMATTER)
            }.getOrElse {
                value
            }

        private fun humanize(
            value: String,
        ): String =
            value
                .lowercase()
                .split('_')
                .joinToString(" ") { part ->
                    part.replaceFirstChar { char ->
                        char.titlecase()
                    }
                }

        private fun formatFileSize(
            bytes: Long,
        ): String =
            when {
                bytes < 1_024 ->
                    "$bytes B"

                bytes < 1_048_576 ->
                    "${bytes / 1_024} KB"

                else ->
                    String.format(
                        "%.1f MB",
                        bytes / 1_048_576.0,
                    )
            }
    }

    /**
     * Row used by Jasper for the DAR report.
     *
     * One DAR entry may produce multiple rows when it contains multiple
     * attachments. The JRXML groups these rows by entryId so the activity
     * information is rendered once while each attachment can be rendered
     * separately.
     */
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
            ): DarReportRow =
                DarReportRow(
                    entryId = entry.id,
                    activityType =
                        humanize(entry.activityType),
                    priority =
                        humanize(entry.priority),
                    occurredAt =
                        formatUtc(entry.occurredAtUtc),
                    notes =
                        entry.notes,
                    attachmentName =
                        attachment?.originalFileName,
                    attachmentMeta =
                        attachment?.let {
                            "${it.mimeType} • ${
                                formatFileSize(
                                    it.fileSizeBytes
                                )
                            }"
                        },
                    attachmentImage =
                        imageBytes?.let {
                            ByteArrayInputStream(it)
                        },
                )
        }
    }

    /**
     * Row used by Jasper for the Incident report.
     *
     * As with DAR rows, incidents may generate multiple rows when several
     * attachments exist. The JRXML groups them by incidentId.
     */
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
            ): IncidentReportRow =
                IncidentReportRow(
                    incidentId =
                        incident.id,
                    incidentType =
                        humanize(incident.incidentType),
                    severity =
                        humanize(incident.severity),
                    status =
                        humanize(incident.status),
                    occurredAt =
                        formatUtc(incident.occurredAtUtc),
                    submittedAt =
                        incident.submittedAtUtc
                            ?.let(::formatUtc)
                            .orEmpty(),
                    locationDetails =
                        incident.locationDetails
                            .orEmpty(),
                    personsInvolved =
                        incident.personsInvolved
                            .orEmpty(),
                    description =
                        incident.description,
                    actionTaken =
                        incident.actionTaken
                            .orEmpty(),
                    attachmentName =
                        attachment?.originalFileName,
                    attachmentMeta =
                        attachment?.let {
                            "${it.mimeType} • ${
                                formatFileSize(
                                    it.fileSizeBytes
                                )
                            }"
                        },
                    attachmentImage =
                        imageBytes?.let {
                            ByteArrayInputStream(it)
                        },
                )
        }
    }
}