package com.modules.employee

import kotlinx.serialization.Serializable

@Serializable
data class CreateEmployeeRequest(
    val companyId: String,
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String? = null,
    val phone: String? = null,
)

@Serializable
data class UpdateEmployeeRequest(
    val employeeNumber: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val email: String? = null,
    val phone: String? = null,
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
    val status: String,
    val accessStatus: String,
    val createdAt: String,
    val updatedAt: String,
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
        status = status.name,
        accessStatus = accessStatus.name,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
    )