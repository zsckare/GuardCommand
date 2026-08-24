package com.modules.company

import kotlinx.serialization.Serializable



@Serializable
data class UpdateCompanyRequest(
    val name: String? = null,
    val status: String? = null,
)

@Serializable
data class CompanyResponse(
    val id: String,
    val name: String,
    val slug: String,
    val tenantCode: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class CreateCompanyAdministratorRequest(
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
)

@Serializable
data class CreateCompanyRequest(
    val name: String,
    val slug: String,
    val tenantCode: String,
    val administrator: CreateCompanyAdministratorRequest,
)

fun Company.toResponse(): CompanyResponse =
    CompanyResponse(
        id = id.toString(),
        name = name,
        slug = slug,
        status = status.name,
        tenantCode = tenantCode,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
    )
