package com.modules.company

import kotlinx.serialization.Serializable


@Serializable
data class CompanyAdministratorResponse(
    val employeeId: String,
    val companyId: String,
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String?,
    val status: String,
    val accessStatus: String,
)