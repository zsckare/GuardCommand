package com.modules.authorization

import com.common.ValidationException
import com.modules.employee.EmployeeService
import java.util.UUID

class EmployeeRoleService(
    private val employeeService:
    EmployeeService,

    private val roleRepository:
    RoleRepository,

    private val employeeRoleRepository:
    EmployeeRoleRepository,
) {

    suspend fun getRoles(
        employeeId: UUID,
        companyId: UUID,
        currentEmployeeId: UUID,
    ): EmployeeRolesResponse {

        /*
         * EmployeeService is authoritative
         * for Employee visibility.
         */
        val employee =
            employeeService.findById(
                companyId =
                    companyId,

                currentEmployeeId =
                    currentEmployeeId,

                id =
                    employeeId,
            )

        val roles =
            employeeRoleRepository
                .getRolesForEmployee(
                    employeeId
                )
                .filter {
                    it.companyId ==
                            companyId
                }

        return EmployeeRolesResponse(
            employeeId =
                employee.id.toString(),

            roles =
                roles.map {
                    it.toResponse()
                },
        )
    }

    suspend fun updateRoles(
        employeeId: UUID,
        companyId: UUID,
        currentEmployeeId: UUID,
        request:
        UpdateEmployeeRolesRequest,
    ): EmployeeRolesResponse {

        /*
         * Validate visibility of the target.
         */
        val employee =
            employeeService.findById(
                companyId =
                    companyId,

                currentEmployeeId =
                    currentEmployeeId,

                id =
                    employeeId,
            )

        val roleIds =
            request.roleIds
                .map { rawId ->

                    try {
                        UUID.fromString(
                            rawId
                        )
                    } catch (
                        _: IllegalArgumentException
                    ) {
                        throw ValidationException(
                            message =
                                "Invalid role ID.",
                        )
                    }
                }
                .distinct()

        val roles =
            roleIds.map { roleId ->

                val role =
                    roleRepository
                        .findById(
                            roleId
                        )
                        ?: throw roleNotFound()

                /*
                 * Only tenant roles belonging
                 * to this Company are assignable
                 * through this endpoint.
                 *
                 * This also blocks SUPER_ADMIN.
                 */
                if (
                    role.companyId !=
                    companyId ||
                    role.scope !=
                    RoleScope.TENANT
                ) {
                    throw roleNotFound()
                }

                role
            }

        val currentTargetRoles =
            employeeRoleRepository
                .getRolesForEmployee(
                    employeeId
                )

        val targetTenantAdministratorRole =
            currentTargetRoles
                .firstOrNull {
                    it.companyId ==
                            companyId &&
                            it.scope ==
                            RoleScope.TENANT &&
                            it.name ==
                            SystemRoles
                                .TENANT_ADMINISTRATOR
                }

        val requestedTenantAdministratorRole =
            roles.firstOrNull {
                it.name ==
                        SystemRoles
                            .TENANT_ADMINISTRATOR
            }

        val targetCurrentlyIsTenantAdmin =
            targetTenantAdministratorRole !=
                    null

        val targetWillBeTenantAdmin =
            requestedTenantAdministratorRole !=
                    null

        /*
         * Determine the privilege level of
         * the employee performing the change.
         */
        val currentEmployeeRoles =
            employeeRoleRepository
                .getRolesForEmployee(
                    currentEmployeeId
                )

        val currentIsSuperAdmin =
            currentEmployeeRoles.any {
                it.scope ==
                        RoleScope.PLATFORM &&
                        it.name ==
                        SystemRoles.SUPER_ADMIN
            }

        val currentIsTenantAdministrator =
            currentEmployeeRoles.any {
                it.companyId ==
                        companyId &&
                        it.scope ==
                        RoleScope.TENANT &&
                        it.name ==
                        SystemRoles
                            .TENANT_ADMINISTRATOR
            }

        /*
         * Only privileged administrators may
         * grant or remove TENANT_ADMINISTRATOR.
         */
        if (
            targetCurrentlyIsTenantAdmin !=
            targetWillBeTenantAdmin
        ) {

            if (
                !currentIsSuperAdmin &&
                !currentIsTenantAdministrator
            ) {
                throw ValidationException(
                    message =
                        "You cannot assign or remove the TENANT_ADMINISTRATOR role.",
                )
            }
        }

        /*
         * Never allow the final administrator
         * of a Company to lose the system role.
         */
        if (
            targetCurrentlyIsTenantAdmin &&
            !targetWillBeTenantAdmin
        ) {

            val administratorRoleId =
                targetTenantAdministratorRole
                    ?.id
                    ?: throw ValidationException(
                        message =
                            "TENANT_ADMINISTRATOR role could not be resolved.",
                    )

            val administratorCount =
                employeeRoleRepository
                    .countEmployeesByRole(
                        administratorRoleId
                    )

            if (
                administratorCount <= 1L
            ) {
                throw ValidationException(
                    message =
                        "The last TENANT_ADMINISTRATOR of a company cannot be removed.",
                )
            }
        }

        employeeRoleRepository
            .replaceEmployeeRoles(
                employeeId =
                    employeeId,

                roleIds =
                    roles.map {
                        it.id
                    },
            )

        return EmployeeRolesResponse(
            employeeId =
                employee.id.toString(),

            roles =
                roles.map {
                    it.toResponse()
                },
        )
    }

    private fun roleNotFound() =
        ValidationException(
            message =
                "One or more roles do not exist.",
        )
}