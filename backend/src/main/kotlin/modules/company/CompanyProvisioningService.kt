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
    private val roleRepository:
    RoleRepository,

    private val permissionRepository:
    PermissionRepository,

    private val authorizationRepository:
    AuthorizationRepository,

    private val employeeRepository:
    EmployeeRepository,

    private val employeeRoleRepository:
    EmployeeRoleRepository,

    private val credentialsRepository:
    CredentialsRepository,

    private val passwordHasher:
    PasswordHasher,
) {

    suspend fun provisionCompany(
        company: Company,
        administrator:
        InitialCompanyAdministratorRequest,
    ): CompanyProvisioningResult {

        /*
         * Every new Company receives its own
         * TENANT_ADMINISTRATOR Role.
         */
        val administratorRole =
            createAdministratorRole(
                company
            )

        /*
         * Create the initial administrator
         * Employee for the Company.
         */
        val employee =
            createAdministratorEmployee(
                company =
                    company,

                administrator =
                    administrator,
            )

        val passwordHash =
            passwordHasher.hash(
                administrator.password
            )

        credentialsRepository
            .createInTransaction(
                employeeId =
                    employee.id,

                passwordHash =
                    passwordHash,

                emailVerified =
                    true,
            )

        /*
         * Assign TENANT_ADMINISTRATOR to the
         * initial Company administrator.
         */
        employeeRoleRepository
            .replaceEmployeeRolesInTransaction(
                employeeId =
                    employee.id,

                roleIds =
                    listOf(
                        administratorRole.id,
                    ),
            )

        return CompanyProvisioningResult(
            company =
                company,

            administratorId =
                employee.id,
        )
    }

    private suspend fun createAdministratorRole(
        company: Company,
    ): Role {

        val administratorRole =
            roleRepository
                .createInTransaction(
                    companyId =
                        company.id,

                    name =
                        SystemRoles
                            .TENANT_ADMINISTRATOR,

                    scope =
                        RoleScope.TENANT,

                    description =
                        "Full administrative access within this company.",
                )

        /*
         * TENANT_ADMINISTRATOR receives every
         * tenant-level permission.
         *
         * platform.* permissions are excluded
         * by PermissionRepository.
         *
         * This means new modules automatically
         * become available to administrators
         * without updating this service.
         */
        val permissions =
            permissionRepository
                .findTenantPermissionsInTransaction()

        authorizationRepository
            .replaceRolePermissionsInTransaction(
                roleId =
                    administratorRole.id,

                permissionIds =
                    permissions.map {
                        it.id
                    },
            )

        return administratorRole
    }

    private suspend fun createAdministratorEmployee(
        company: Company,
        administrator:
        InitialCompanyAdministratorRequest,
    ) =
        employeeRepository
            .createInTransaction(
                companyId =
                    company.id,

                employeeNumber =
                    administrator
                        .employeeNumber
                        .trim(),

                firstName =
                    administrator
                        .firstName
                        .trim(),

                lastName =
                    administrator
                        .lastName
                        .trim(),

                email =
                    administrator
                        .email
                        .trim()
                        .lowercase(),

                phone =
                    null,

                accessStatus =
                    EmployeeAccessStatus.ACTIVE,
            )
}

data class CompanyProvisioningResult(
    val company: Company,
    val administratorId: UUID,
)