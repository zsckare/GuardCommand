package com.modules.authorization

import com.common.ForbiddenException
import java.util.UUID

class AuthorizationService(
    private val repository:
    AuthorizationRepository,

    private val permissionRepository:
    PermissionRepository,

    private val systemRoleService:
    SystemRoleService,
) {

    suspend fun getPermissions(
        employeeId: UUID,
    ): Set<String> {

        /*
         * SUPER_ADMIN receives every
         * permission registered in the
         * platform.
         *
         * This is also important for the
         * frontend because /me uses this
         * list to determine which modules
         * and actions should be visible.
         */
        if (
            systemRoleService
                .isSuperAdmin(
                    employeeId
                )
        ) {
            return permissionRepository
                .findAll()
                .map {
                    it.code
                }
                .toSet()
        }

        return repository
            .getPermissionCodesForEmployee(
                employeeId
            )
    }

    suspend fun requirePermission(
        employeeId: UUID,
        permission: String,
    ) {

        /*
         * SUPER_ADMIN bypasses the normal
         * permission system.
         */
        if (
            systemRoleService
                .isSuperAdmin(
                    employeeId
                )
        ) {
            return
        }

        val permissions =
            repository
                .getPermissionCodesForEmployee(
                    employeeId
                )

        if (
            permission !in
            permissions
        ) {
            throw ForbiddenException(
                code =
                    "FORBIDDEN",
                message =
                    "You do not have permission to perform this action.",
            )
        }
    }
}