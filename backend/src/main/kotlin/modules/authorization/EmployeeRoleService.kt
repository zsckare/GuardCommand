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
         *
         * This enforces:
         *
         * - Company isolation
         * - SUPER_ADMIN access
         * - TENANT_ADMINISTRATOR access
         * - Branch Scope for normal employees
         * - Self access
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
         * Before changing roles, verify that
         * the current Employee is allowed to
         * access the target Employee.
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
                 * Never allow a Role from
                 * another Company to be
                 * assigned.
                 */
                if (
                    role.companyId !=
                    companyId
                ) {
                    throw roleNotFound()
                }

                role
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