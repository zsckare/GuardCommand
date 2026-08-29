package com.modules.dar

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object DarEntriesTable :
    Table("dar_entries") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val shiftId =
        javaUUID("shift_id")

    val employeeId =
        javaUUID("employee_id")

    val activityType =
        varchar(
            "activity_type",
            40,
        )

    val priority =
        varchar(
            "priority",
            20,
        )

    val occurredAt =
        timestampWithTimeZone(
            "occurred_at",
        )

    val notes =
        text("notes")

    val createdAt =
        timestampWithTimeZone(
            "created_at",
        )

    val updatedAt =
        timestampWithTimeZone(
            "updated_at",
        )

    override val primaryKey =
        PrimaryKey(id)
}

object DarEntryAttachmentsTable :
    Table("dar_entry_attachments") {

    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val shiftId =
        javaUUID("shift_id")

    val darEntryId =
        javaUUID("dar_entry_id")

    val attachmentType =
        varchar(
            "attachment_type",
            20,
        )

    val originalFileName =
        varchar(
            "original_file_name",
            255,
        )

    val storageKey =
        varchar(
            "storage_key",
            700,
        )

    val mimeType =
        varchar(
            "mime_type",
            100,
        )

    val fileSizeBytes =
        long(
            "file_size_bytes",
        )

    val createdAt =
        timestampWithTimeZone(
            "created_at",
        )

    override val primaryKey =
        PrimaryKey(id)
}
