package com.modules.auth

import com.modules.employee.EmployeesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object EmployeeCredentialsTable : Table("employee_credentials") {

    val employeeId =
        javaUUID("employee_id")
            .references(EmployeesTable.id)

    val passwordHash =
        text("password_hash")

    val emailVerifiedAt =
        timestampWithTimeZone("email_verified_at")
            .nullable()

    val passwordChangedAt =
        timestampWithTimeZone("password_changed_at")

    val failedLoginAttempts =
        integer("failed_login_attempts")

    val lockedUntil =
        timestampWithTimeZone("locked_until")
            .nullable()

    val createdAt =
        timestampWithTimeZone("created_at")

    val updatedAt =
        timestampWithTimeZone("updated_at")

    override val primaryKey =
        PrimaryKey(employeeId)
}