package com.modules.company

import kotlinx.serialization.Serializable

@Serializable
data class CreateCompanyRequest(
    val name: String,
    val slug: String,
    val tenantCode: String,
)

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