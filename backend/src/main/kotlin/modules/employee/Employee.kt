package com.modules.employee

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

enum class EmployeeStatus {
    ACTIVE,
    INACTIVE,
    TERMINATED
}

enum class EmployeeAccessStatus {
    DISABLED,
    INVITED,
    ACTIVE,
    SUSPENDED,
    PENDING
}

data class Employee(
    val id: UUID,
    val companyId: UUID,
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String?,
    val phone: String?,

    val payType: EmployeePayType?,
    val salaryAmount: BigDecimal?,
    val payFrequency: EmployeePayFrequency?,
    val hourlyRate: BigDecimal?,
    val socialSecurityLast4: String?,

    val status: EmployeeStatus,
    val accessStatus: EmployeeAccessStatus,
    val authSubject: String?,
    val version: Long,
    val isDeleted: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)