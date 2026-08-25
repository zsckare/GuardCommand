package com.modules.employee

import kotlinx.serialization.Serializable

@Serializable
data class CreateEmployeeRequest(
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String?,
    val phone: String?,

    val payType: String?,
    val salaryAmount: String?,
    val payFrequency: String?,
    val hourlyRate: String?,

    val socialSecurityNumber: String?,
)

@Serializable
data class UpdateEmployeeRequest(
    val employeeNumber: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val email: String? = null,
    val phone: String? = null,

    val payType: String? = null,
    val salaryAmount: String? = null,
    val payFrequency: String? = null,
    val hourlyRate: String? = null,

    val socialSecurityNumber: String? = null,

    val status: String? = null,
)

@Serializable
data class EmployeeResponse(
    val id: String,
    val companyId: String,
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String?,
    val phone: String?,

    val payType: String?,
    val salaryAmount: String?,
    val payFrequency: String?,
    val hourlyRate: String?,
    val socialSecurityLast4: String?,

    val status: String,
    val accessStatus: String,
)

fun Employee.toResponse(): EmployeeResponse =
    EmployeeResponse(
        id = id.toString(),
        companyId = companyId.toString(),
        employeeNumber = employeeNumber,
        firstName = firstName,
        lastName = lastName,
        email = email,
        phone = phone,

        payType = payType?.name,
        salaryAmount = salaryAmount?.toPlainString(),
        payFrequency = payFrequency?.name,
        hourlyRate = hourlyRate?.toPlainString(),
        socialSecurityLast4 = socialSecurityLast4,

        status = status.name,
        accessStatus = accessStatus.name,
    )
