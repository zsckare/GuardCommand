package com.modules.incidents

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object IncidentReportsTable :
    Table("incident_reports") {

    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val shiftId = javaUUID("shift_id")
    val employeeId = javaUUID("employee_id")

    val incidentType =
        varchar("incident_type", 40)

    val severity =
        varchar("severity", 20)

    val status =
        varchar("status", 20)

    val occurredAt =
        timestampWithTimeZone("occurred_at")

    val locationDetails =
        varchar("location_details", 500)
            .nullable()

    val personsInvolved =
        text("persons_involved")
            .nullable()

    val description =
        text("description")

    val actionTaken =
        text("action_taken")
            .nullable()

    val submittedAt =
        timestampWithTimeZone("submitted_at")
            .nullable()

    val createdAt =
        timestampWithTimeZone("created_at")

    val updatedAt =
        timestampWithTimeZone("updated_at")

    override val primaryKey =
        PrimaryKey(id)
}

object IncidentReportAttachmentsTable :
    Table("incident_report_attachments") {

    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val shiftId = javaUUID("shift_id")

    val incidentReportId =
        javaUUID("incident_report_id")

    val attachmentType =
        varchar("attachment_type", 20)

    val originalFileName =
        varchar("original_file_name", 255)

    val storageKey =
        varchar("storage_key", 700)

    val mimeType =
        varchar("mime_type", 100)

    val fileSizeBytes =
        long("file_size_bytes")

    val createdAt =
        timestampWithTimeZone("created_at")

    override val primaryKey =
        PrimaryKey(id)
}
