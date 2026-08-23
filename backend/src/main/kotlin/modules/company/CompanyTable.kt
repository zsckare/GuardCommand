package com.modules.company

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object CompaniesTable : Table("companies") {

    val id = javaUUID("id")

    val name = varchar("name", 255)

    val slug = varchar("slug", 100)

    val status = varchar("status", 50)

    val tenantCode = varchar("tenant_code", 12)

    val createdAt = timestampWithTimeZone("created_at")

    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}