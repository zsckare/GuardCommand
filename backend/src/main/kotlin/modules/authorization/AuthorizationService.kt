package com.modules.authorization

import com.common.ForbiddenException
import java.util.UUID

class AuthorizationService(
    private val authorizationRepository: AuthorizationRepository,
) {

    suspend fun getPermissions(
        employeeId: UUID,
    ): Set<String> =
        authorizationRepository
            .getPermissionCodesForEmployee(employeeId)

    suspend fun requirePermission(
        employeeId: UUID,
        permission: String,
    ) {
        val permissions =
            getPermissions(employeeId)

        if (permission !in permissions) {
            throw ForbiddenException(
                code = "PERMISSION_DENIED",
                message = "You do not have permission to perform this action."
            )
        }
    }
}