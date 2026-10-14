package com.modules.auth

import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object AuthSessionsTable : Table("auth_sessions") {

    val id = javaUUID("id")

    val employeeId =
        javaUUID("employee_id")
            .references(EmployeesTable.id)

    val activeCompanyId = javaUUID("active_company_id").nullable()

    val createdAt =
        timestampWithTimeZone("created_at")

    val expiresAt =
        timestampWithTimeZone("expires_at")

    val lastUsedAt =
        timestampWithTimeZone("last_used_at")

    val revokedAt =
        timestampWithTimeZone("revoked_at")
            .nullable()

    val ipAddress =
        varchar("ip_address", 64)
            .nullable()

    val userAgent =
        text("user_agent")
            .nullable()

    override val primaryKey = PrimaryKey(id)
}