package com.modules.authorization

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.employee.EmployeeRepository
import java.util.UUID

class EmployeeRoleService(
    private val employeeRepository: EmployeeRepository,
    private val roleRepository: RoleRepository,
    private val employeeRoleRepository: EmployeeRoleRepository,
) {

    suspend fun getRoles(
        employeeId: UUID,
        companyId: UUID,
    ): EmployeeRolesResponse {

        val employee =
            employeeRepository.findById(employeeId)
                ?: throw employeeNotFound()

        // Protección multi-tenant.
        if (employee.companyId != companyId) {
            throw employeeNotFound()
        }

        val roles =
            employeeRoleRepository
                .getRolesForEmployee(employeeId)
                .filter {
                    it.companyId == companyId
                }

        return EmployeeRolesResponse(
            employeeId = employee.id.toString(),
            roles = roles.map { it.toResponse() },
        )
    }

    suspend fun updateRoles(
        employeeId: UUID,
        companyId: UUID,
        request: UpdateEmployeeRolesRequest,
    ): EmployeeRolesResponse {

        val employee =
            employeeRepository.findById(employeeId)
                ?: throw employeeNotFound()

        if (employee.companyId != companyId) {
            throw employeeNotFound()
        }

        val roleIds =
            request.roleIds
                .map { rawId ->
                    try {
                        UUID.fromString(rawId)
                    } catch (_: IllegalArgumentException) {
                        throw ValidationException(
                            message = "Invalid role ID."
                        )
                    }
                }
                .distinct()

        val roles =
            roleIds.map { roleId ->
                val role =
                    roleRepository.findById(roleId)
                        ?: throw ValidationException(
                            message = "One or more roles do not exist."
                        )

                // Importantísimo para tenant isolation.
                if (role.companyId != companyId) {
                    throw ValidationException(
                        message = "One or more roles do not exist."
                    )
                }

                role
            }

        employeeRoleRepository.replaceEmployeeRoles(
            employeeId = employeeId,
            roleIds = roles.map { it.id },
        )

        return EmployeeRolesResponse(
            employeeId = employee.id.toString(),
            roles = roles.map { it.toResponse() },
        )
    }

    private fun employeeNotFound() =
        NotFoundException(
            code = "EMPLOYEE_NOT_FOUND",
            message = "The requested employee does not exist."
        )
}