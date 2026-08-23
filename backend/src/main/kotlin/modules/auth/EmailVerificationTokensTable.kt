package com.modules.auth

import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object EmailVerificationTokensTable :
    Table("email_verification_tokens") {

    val id =
        javaUUID("id")

    val employeeId =
        javaUUID("employee_id")
            .references(EmployeesTable.id)

    val tokenHash =
        varchar("token_hash", 128)

    val expiresAt =
        timestampWithTimeZone("expires_at")

    val usedAt =
        timestampWithTimeZone("used_at")
            .nullable()

    val createdAt =
        timestampWithTimeZone("created_at")

    override val primaryKey =
        PrimaryKey(id)
}