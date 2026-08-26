package com.modules.company

import com.modules.auth.CredentialsRepository
import com.modules.authorization.AuthorizationRepository
import com.modules.authorization.EmployeeRoleRepository
import com.modules.authorization.PermissionRepository
import com.modules.authorization.Role
import com.modules.authorization.RoleRepository
import com.modules.authorization.RoleScope
import com.modules.authorization.SystemRoles
import com.modules.branch.BranchRepository
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.modules.schedule.breaktype.BreakTreatment
import com.modules.schedule.breaktype.BreakTypeRepository
import com.modules.schedule.settings.CompanyScheduleSettingsRepository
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

    private val branchRepository:
    BranchRepository,

    private val companyScheduleSettingsRepository:
    CompanyScheduleSettingsRepository,

    private val breakTypeRepository:
    BreakTypeRepository,
) {

    private val DEFAULT_BREAK_TYPES =
        listOf(
            DefaultBreakType(
                code =
                    "MEAL",

                name =
                    "MEAL",

                payrollTreatment =
                    BreakTreatment.BASE,

                billingTreatment =
                    BreakTreatment.BASE,
            ),

            DefaultBreakType(
                code =
                    "REST",

                name =
                    "REST",

                payrollTreatment =
                    BreakTreatment.NONE,

                billingTreatment =
                    BreakTreatment.NONE,
            ),
        )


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

        /*
         * The initial administrator is created
         * with credentials immediately because
         * this is the bootstrap account for the
         * new Company.
         */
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

        /*
         * Every Company starts with a basic
         * Branch catalog.
         */
        createDefaultBranches(
            company =
                company,
        )

        /*
         * Every Company receives its default
         * Schedule General Settings.
         *
         * Defaults:
         *
         * Week Start Day:
         * MONDAY
         *
         * Week Start Time:
         * 00:00
         *
         * Payroll Split Day:
         * false
         *
         * Billing Split Day:
         * false
         */
        companyScheduleSettingsRepository
            .createInTransaction(
                companyId =
                    company.id,
            )

        createDefaultBreakTypes(
            company =
                company,
        )

        return CompanyProvisioningResult(
            company =
                company,

            administratorId =
                employee.id,
        )
    }

    private fun createDefaultBreakTypes(
        company: Company,
    ) {

        DEFAULT_BREAK_TYPES
            .forEach { breakType ->

                breakTypeRepository
                    .createInTransaction(
                        companyId =
                            company.id,

                        code =
                            breakType.code,

                        name =
                            breakType.name,

                        payrollTreatment =
                            breakType.payrollTreatment,

                        billingTreatment =
                            breakType.billingTreatment,

                        defaultDurationMinutes =
                            null,
                    )
            }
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

    /*
     * Creates the initial Branch catalog
     * for every newly provisioned Company.
     */
    private fun createDefaultBranches(
        company: Company,
    ) {

        DEFAULT_BRANCHES
            .forEach { branch ->

                branchRepository
                    .createInTransaction(
                        companyId =
                            company.id,

                        code =
                            branch.code,

                        name =
                            branch.name,
                    )
            }
    }

    companion object {

        /*
         * Default Branch catalog.
         */
        private val DEFAULT_BRANCHES =
            listOf(
                DefaultBranch(
                    code =
                        "MAIN",

                    name =
                        "Main Branch",
                ),

                DefaultBranch(
                    code =
                        "OPERATIONS",

                    name =
                        "Operations",
                ),

                DefaultBranch(
                    code =
                        "ADMIN",

                    name =
                        "Administration",
                ),
            )
    }
}

private data class DefaultBranch(
    val code: String,
    val name: String,
)

data class CompanyProvisioningResult(
    val company: Company,
    val administratorId: UUID,
)


private data class DefaultBreakType(
    val code: String,
    val name: String,

    val payrollTreatment:
    BreakTreatment,

    val billingTreatment:
    BreakTreatment,
)