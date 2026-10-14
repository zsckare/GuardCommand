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
data class EmployeeLoginRequest(
    val tenantCode: String,
    val employeeNumber: String,
    val password: String,
)

@Serializable
data class EmployeeLoginAccessResponse(
    val employeeId: String,
    val tenantCode: String,
    val employeeNumber: String,
    val enabled: Boolean,
    val passwordConfigured: Boolean,
    val passwordChangedAt: String?,
)

@Serializable
data class UpdateEmployeeLoginAccessRequest(
    val enabled: Boolean,
)

@Serializable
data class LoginRequest(
    val tenantCode: String,
    val email: String,
    val password: String,
)

@Serializable
data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
)
@Serializable
data class MeResponse(
    val employeeId: String,
    val companyId: String,
    val employeeNumber: String,
    val firstName: String,
    val lastName: String,
    val email: String?,
    val permissions: List<String>,
    val isPlatformSuperAdmin: Boolean = false,
)
@Serializable
data class RefreshRequest(
    val refreshToken: String,
)

@Serializable
data class RefreshResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
)

@Serializable
data class AcceptInvitationRequest(
    val token: String,
    val password: String,
)


@Serializable
data class VerifyEmailRequest(
    val token: String,
)

@Serializable
data class EmailVerificationResponse(
    val message: String,
)
@Serializable
data class DevelopmentVerificationTokenResponse(
    val token: String,
)
/** Tenant selection contract / Contrato para selección de tenants. */
@Serializable
data class SwitchTenantRequest(val companyId: String)

@Serializable
data class TenantSummary(
    val id: String,
    val name: String,
    val tenantCode: String,
)

@Serializable
data class AvailableTenantsResponse(val tenants: List<TenantSummary>)

@Serializable
data class TenantSwitchResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
    val companyId: String,
)
