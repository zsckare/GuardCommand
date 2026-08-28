package com.modules.postorders

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object PostOrdersTable : Table("post_orders") {
    val id =
        javaUUID("id")

    val companyId =
        javaUUID("company_id")

    val clientId =
        javaUUID("client_id")

    val locationId =
        javaUUID("location_id")

    val title =
        varchar("title", 200)

    val status =
        varchar("status", 20)

    val currentVersionId =
        javaUUID("current_version_id")
            .nullable()

    val createdByEmployeeId =
        javaUUID("created_by_employee_id")

    val createdAt =
        timestampWithTimeZone("created_at")

    val updatedAt =
        timestampWithTimeZone("updated_at")

    override val primaryKey =
        PrimaryKey(id)
}

object PostOrderVersionsTable :
    Table("post_order_versions") {

    val id =
        javaUUID("id")

    val postOrderId =
        javaUUID("post_order_id")

    val versionNumber =
        integer("version_number")

    val originalFileName =
        varchar("original_file_name", 255)

    val storageKey =
        varchar("storage_key", 700)

    val fileSizeBytes =
        long("file_size_bytes")

    val mimeType =
        varchar("mime_type", 100)

    val notes =
        varchar("notes", 1000)
            .nullable()

    val createdByEmployeeId =
        javaUUID("created_by_employee_id")

    val createdAt =
        timestampWithTimeZone("created_at")

    val publishedAt =
        timestampWithTimeZone("published_at")

    override val primaryKey =
        PrimaryKey(id)
}
