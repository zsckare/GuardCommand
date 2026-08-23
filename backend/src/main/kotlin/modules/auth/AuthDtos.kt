package com.modules.auth

import kotlinx.serialization.Serializable

@Serializable
data class SetPasswordRequest(
    val password: String,
)

@Serializable
data class MessageResponse(
    val message: String,
)
@Serializable
data class LoginRequest(
    val tenantCode: String,
    val email: String,
    val password: String,
)

@Serializable
data class LoginResponse(
    val employeeId: String,
    val companyId: String,
    val message: String,
)