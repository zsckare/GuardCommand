package com.modules.dev

import kotlinx.serialization.Serializable

/**
 * Response returned by the development employee seeder.
 *
 * The endpoint intentionally does not accept a request body. The amount of
 * employees, password, compensation defaults and mobile access behavior are
 * controlled by the development service.
 */
@Serializable
data class DevelopmentEmployeeSeedResponse(
    val companyId: String,
    val createdCount: Int,
    val mobileAccessEnabled: Boolean,
    val employees: List<DevelopmentSeededEmployeeResponse>,
)

@Serializable
data class DevelopmentSeededEmployeeResponse(
    val id: String,
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String?,
    val branchId: String,
    val hourlyRate: String,
)
