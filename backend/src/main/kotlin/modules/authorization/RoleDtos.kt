package com.modules.authorization

import kotlinx.serialization.Serializable

@Serializable
data class CreateRoleRequest(
    val name: String,
    val description: String? = null,
)

@Serializable
data class UpdateRoleRequest(
    val name: String? = null,
    val description: String? = null,
    val status: String? = null,
)

@Serializable
data class RoleResponse(
    val id: String,
    val companyId: String?,
    val name: String,
    val scope: String,
    val description: String?,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class PermissionResponse(
    val id: String,
    val code: String,
    val name: String,
    val description: String?,
    val module: String,
)

fun Role.toResponse(): RoleResponse =
    RoleResponse(
        id = id.toString(),
        companyId = companyId?.toString(),
        name = name,
        scope = scope.name,
        description = description,
        status = status.name,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
    )

fun Permission.toResponse(): PermissionResponse =
    PermissionResponse(
        id = id.toString(),
        code = code,
        name = name,
        description = description,
        module = module,
    )


@Serializable
data class UpdateRolePermissionsRequest(
    val permissionIds: List<String>,
)

@Serializable
data class RolePermissionsResponse(
    val roleId: String,
    val permissions: List<PermissionResponse>,
)
@Serializable
data class UpdateEmployeeRolesRequest(
    val roleIds: List<String>,
)

@Serializable
data class EmployeeRolesResponse(
    val employeeId: String,
    val roles: List<RoleResponse>,
)