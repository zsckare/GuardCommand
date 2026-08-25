package com.modules.company

import com.modules.auth.CredentialsRepository
import com.modules.authorization.AuthorizationRepository
import com.modules.authorization.EmployeeRoleRepository
import com.modules.authorization.PermissionRepository
import com.modules.authorization.Role
import com.modules.authorization.RoleRepository
import com.modules.authorization.RoleScope
import com.modules.authorization.SystemRoles
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.security.PasswordHasher
import java.util.UUID

class CompanyProvisioningService(
    private val roleRepository: RoleRepository,
    private val permissionRepository: PermissionRepository,
    private val authorizationRepository: AuthorizationRepository,
    private val employeeRepository: EmployeeRepository,
    private val employeeRoleRepository: EmployeeRoleRepository,
    private val credentialsRepository: CredentialsRepository,
    private val passwordHasher: PasswordHasher,
) {

    suspend fun provisionCompany(
        company: Company,
        administrator: CreateCompanyAdministratorRequest,
    ): CompanyProvisioningResult {

        val administratorRole =
            createAdministratorRole(company)

        val employee =
            createAdministratorEmployee(
                company = company,
                administrator = administrator,
            )
        val passwordHash =
            passwordHasher.hash(
                administrator.password
            )

        credentialsRepository.createInTransaction(
            employeeId = employee.id,
            passwordHash = passwordHash,
            emailVerified = true,
        )

        employeeRoleRepository
            .replaceEmployeeRolesInTransaction(
                employeeId = employee.id,
                roleIds = listOf(
                    administratorRole.id,
                ),
            )

        return CompanyProvisioningResult(
            company = company,
            administratorId = employee.id,
        )
    }

    private suspend fun createAdministratorRole(
        company: Company,
    ): Role {

        val administratorRole =
            roleRepository.createInTransaction(
                companyId = company.id,
                name = SystemRoles.TENANT_ADMINISTRATOR,
                scope = RoleScope.TENANT,
                description =
                    "Full administrative access within this company.",
            )

        val permissions =
            permissionRepository
                .findByCodesInTransaction(
                    TENANT_ADMIN_PERMISSIONS,
                )

        authorizationRepository
            .replaceRolePermissionsInTransaction(
                roleId = administratorRole.id,
                permissionIds =
                    permissions.map { it.id },
            )

        return administratorRole
    }

    private suspend fun createAdministratorEmployee(
        company: Company,
        administrator: CreateCompanyAdministratorRequest,
    ) =
        employeeRepository.createInTransaction(
            companyId = company.id,
            employeeNumber =
                administrator.employeeNumber.trim(),
            firstName =
                administrator.firstName.trim(),
            lastName =
                administrator.lastName.trim(),
            email =
                administrator.email
                    .trim()
                    .lowercase(),
            phone = null,
            accessStatus =
                EmployeeAccessStatus.ACTIVE,
        )

    companion object {
        private val TENANT_ADMIN_PERMISSIONS =
            listOf(
                "employee.view",
                "employee.create",
                "employee.update",
                "role.view",
                "role.create",
                "role.update",
                "role.permissions.manage",
                "employee.roles.manage",
                "permission.view",
                "client.view",
                "client.create",
                "client.update",
            )
    }
}

data class CompanyProvisioningResult(
    val company: Company,
    val administratorId: UUID,
)