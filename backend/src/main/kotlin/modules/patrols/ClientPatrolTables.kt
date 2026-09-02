package com.modules.patrols

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

/** Exposed mapping for reusable Client Patrol Templates. */
object ClientPatrolTemplatesTable :
    Table("client_patrol_templates") {

    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val clientId = javaUUID("client_id")
    val name = varchar("name", 200)
    val description = text("description").nullable()
    val status = varchar("status", 20)
    val createdByEmployeeId = javaUUID("created_by_employee_id")
    val updatedByEmployeeId = javaUUID("updated_by_employee_id")
    val createdAt = timestampWithTimeZone("created_at")
    val updatedAt = timestampWithTimeZone("updated_at")

    override val primaryKey = PrimaryKey(id)
}

/**
 * Exposed mapping for ordered Patrol Template checkpoints.
 *
 * Mapeo Exposed para checkpoints ordenados de Patrol Templates.
 */
object ClientPatrolTemplateCheckpointsTable :
    Table("client_patrol_template_checkpoints") {

    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val patrolTemplateId = javaUUID("patrol_template_id")
    val name = varchar("name", 200)
    val instructions = text("instructions").nullable()
    val sortOrder = integer("sort_order")
    val required = bool("required")

    val requireNote = bool("require_note")
    val requirePhoto = bool("require_photo")
    val requireGps = bool("require_gps")

    val createdAt = timestampWithTimeZone("created_at")

    override val primaryKey = PrimaryKey(id)
}

/** Exposed mapping for Location/Site Patrol Template scopes. */
object ClientPatrolTemplateAssignmentsTable :
    Table("client_patrol_template_assignments") {

    val id = javaUUID("id")
    val companyId = javaUUID("company_id")
    val clientId = javaUUID("client_id")
    val patrolTemplateId = javaUUID("patrol_template_id")
    val locationId = javaUUID("location_id")
    val siteId = javaUUID("site_id").nullable()
    val createdAt = timestampWithTimeZone("created_at")

    override val primaryKey = PrimaryKey(id)
}