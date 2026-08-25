package com.modules.authorization

import java.util.UUID

class SystemRoleService(
    private val employeeRoleRepository:
    EmployeeRoleRepository,
) {

    suspend fun isSuperAdmin(
        employeeId: UUID,
    ): Boolean {

        val roles =
            employeeRoleRepository
                .getRolesForEmployee(
                    employeeId
                )

        return roles.any { role ->
            role.scope ==
                    RoleScope.PLATFORM &&
                    role.name ==
                    SystemRoles.SUPER_ADMIN &&
                    role.status ==
                    RoleStatus.ACTIVE
        }
    }

    suspend fun isTenantAdministrator(
        companyId: UUID,
        employeeId: UUID,
    ): Boolean {

        val roles =
            employeeRoleRepository
                .getRolesForEmployee(
                    employeeId
                )

        return roles.any { role ->
            role.scope ==
                    RoleScope.TENANT &&
                    role.companyId ==
                    companyId &&
                    role.name ==
                    SystemRoles
                        .TENANT_ADMINISTRATOR &&
                    role.status ==
                    RoleStatus.ACTIVE
        }
    }
}