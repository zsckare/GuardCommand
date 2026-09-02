package com.modules.executionevidence

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/** Database mapping introduced by Flyway V089. */
object ShiftTaskAttachmentsTable :
    Table("shift_task_attachments") {

    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val shiftId = javaUUID("shift_id")
    val shiftTaskId = javaUUID("shift_task_id")
    val originalFileName = varchar("original_file_name", 255)
    val storageKey = varchar("storage_key", 700)
    val mimeType = varchar("mime_type", 100)
    val fileSizeBytes = long("file_size_bytes")
    val createdByEmployeeId = javaUUID("created_by_employee_id")
    val createdAt = timestampWithTimeZone("created_at")

    override val primaryKey = PrimaryKey(id)
}

/** Database mapping introduced by Flyway V089. */
object ShiftPatrolCheckpointAttachmentsTable :
    Table("shift_patrol_checkpoint_attachments") {

    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val shiftId = javaUUID("shift_id")
    val shiftPatrolId = javaUUID("shift_patrol_id")
    val checkpointId = javaUUID("checkpoint_id")
    val originalFileName = varchar("original_file_name", 255)
    val storageKey = varchar("storage_key", 700)
    val mimeType = varchar("mime_type", 100)
    val fileSizeBytes = long("file_size_bytes")
    val createdByEmployeeId = javaUUID("created_by_employee_id")
    val createdAt = timestampWithTimeZone("created_at")

    override val primaryKey = PrimaryKey(id)
}
