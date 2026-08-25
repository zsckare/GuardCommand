package com.modules.employee

import com.modules.company.CompaniesTable
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object EmployeesTable : Table("employees") {

    val id = javaUUID("id")

    val companyId = javaUUID("company_id")
        .references(CompaniesTable.id)

    val employeeNumber = varchar("employee_number", 50)

    val firstName = varchar("first_name", 100)

    val lastName = varchar("last_name", 100)

    val email = varchar("email", 320)
        .nullable()

    val phone = varchar("phone", 50)
        .nullable()

    val status = varchar("status", 30)

    val accessStatus = varchar("access_status", 30)

    val authSubject = varchar("auth_subject", 255)
        .nullable()

    val version = long("version")

    val isDeleted = bool("is_deleted")

    val createdAt = timestampWithTimeZone("created_at")

    val updatedAt = timestampWithTimeZone("updated_at")
    val payType =
        varchar("pay_type", 20)
            .nullable()

    val salaryAmount =
        decimal(
            "salary_amount",
            precision = 12,
            scale = 2,
        )
            .nullable()

    val payFrequency =
        varchar("pay_frequency", 20)
            .nullable()

    val hourlyRate =
        decimal(
            "hourly_rate",
            precision = 12,
            scale = 2,
        )
            .nullable()

    val ssnEncrypted =
        text("ssn_encrypted")
            .nullable()

    val ssnLast4 =
        varchar("ssn_last4", 4)
            .nullable()
    override val primaryKey = PrimaryKey(id)
}