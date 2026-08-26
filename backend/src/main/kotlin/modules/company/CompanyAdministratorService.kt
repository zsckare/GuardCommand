package com.modules.company

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.database.dbTransaction
import com.modules.authorization.EmployeeRoleRepository
import com.modules.authorization.RoleRepository
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import java.util.UUID

class CompanyAdministratorService(
    private val companyRepository:
    CompanyRepository,

    private val employeeRepository:
    EmployeeRepository,

    private val roleRepository:
    RoleRepository,

    private val employeeRoleRepository:
    EmployeeRoleRepository,
) {

    suspend fun list(
        companyId: UUID,
    ): List<CompanyAdministratorResponse> {

        companyRepository
            .findById(
                companyId
            )
            ?: throw companyNotFound()

        val administratorRole =
            roleRepository
                .findTenantAdministrator(
                    companyId
                )
                ?: return emptyList()

        return employeeRepository
            .findAllByCompany(
                companyId
            )
            .filter { employee ->

                employeeRoleRepository
                    .getRolesForEmployee(
                        employee.id
                    )
                    .any { role ->
                        role.id ==
                                administratorRole.id
                    }
            }
            .map { employee ->
                employee
                    .toAdministratorResponse()
            }
    }

    suspend fun create(
        companyId: UUID,
        request:
        CreateCompanyAdministratorRequest,
    ): CompanyAdministratorResponse {

        companyRepository
            .findById(
                companyId
            )
            ?: throw companyNotFound()

        val employeeNumber =
            request.employeeNumber
                .trim()

        val firstName =
            request.firstName
                .trim()

        val lastName =
            request.lastName
                .trim()

        val email =
            request.email
                .trim()
                .lowercase()

        validate(
            employeeNumber =
                employeeNumber,

            firstName =
                firstName,

            lastName =
                lastName,

            email =
                email,
        )

        if (
            employeeRepository
                .findByEmployeeNumber(
                    companyId =
                        companyId,

                    employeeNumber =
                        employeeNumber,
                ) != null
        ) {
            throw ConflictException(
                code =
                    "EMPLOYEE_NUMBER_ALREADY_EXISTS",

                message =
                    "An employee with this employee number already exists.",
            )
        }

        if (
            employeeRepository
                .findByEmail(
                    companyId =
                        companyId,

                    email =
                        email,
                ) != null
        ) {
            throw ConflictException(
                code =
                    "EMPLOYEE_EMAIL_ALREADY_EXISTS",

                message =
                    "An employee with this email already exists.",
            )
        }

        val administratorRole =
            roleRepository
                .findTenantAdministrator(
                    companyId
                )
                ?: throw IllegalStateException(
                    "TENANT_ADMINISTRATOR role is missing for company $companyId"
                )

        return dbTransaction {

            /*
             * Additional administrators enter
             * through the normal onboarding
             * lifecycle.
             *
             * No credentials are created here.
             */
            val employee =
                employeeRepository
                    .createInTransaction(
                        companyId =
                            companyId,

                        employeeNumber =
                            employeeNumber,

                        firstName =
                            firstName,

                        lastName =
                            lastName,

                        email =
                            email,

                        phone =
                            null,

                        accessStatus =
                            EmployeeAccessStatus
                                .PENDING,
                    )

            employeeRoleRepository
                .replaceEmployeeRolesInTransaction(
                    employeeId =
                        employee.id,

                    roleIds =
                        listOf(
                            administratorRole.id
                        ),
                )

            employee
                .toAdministratorResponse()
        }
    }

    suspend fun remove(
        companyId: UUID,
        employeeId: UUID,
    ) {

        companyRepository
            .findById(
                companyId
            )
            ?: throw companyNotFound()

        val employee =
            employeeRepository
                .findById(
                    employeeId
                )
                ?: throw employeeNotFound()

        if (
            employee.companyId !=
            companyId
        ) {
            throw employeeNotFound()
        }

        val administratorRole =
            roleRepository
                .findTenantAdministrator(
                    companyId
                )
                ?: throw IllegalStateException(
                    "TENANT_ADMINISTRATOR role is missing for company $companyId"
                )

        val currentRoles =
            employeeRoleRepository
                .getRolesForEmployee(
                    employeeId
                )

        if (
            currentRoles.none {
                it.id ==
                        administratorRole.id
            }
        ) {
            throw ValidationException(
                message =
                    "The employee is not an administrator of this company.",
            )
        }

        val administrators =
            list(
                companyId
            )

        /*
         * A Company must never be left
         * without a TENANT_ADMINISTRATOR.
         */
        if (
            administrators.size <= 1
        ) {
            throw ConflictException(
                code =
                    "LAST_COMPANY_ADMINISTRATOR",

                message =
                    "A company must have at least one administrator.",
            )
        }

        val remainingRoleIds =
            currentRoles
                .filter {
                    it.id !=
                            administratorRole.id
                }
                .map {
                    it.id
                }

        employeeRoleRepository
            .replaceEmployeeRoles(
                employeeId =
                    employeeId,

                roleIds =
                    remainingRoleIds,
            )
    }

    private fun validate(
        employeeNumber: String,
        firstName: String,
        lastName: String,
        email: String,
    ) {

        if (
            employeeNumber.isBlank() ||
            firstName.isBlank() ||
            lastName.isBlank() ||
            email.isBlank()
        ) {
            throw ValidationException(
                message =
                    "All administrator fields are required.",
            )
        }
    }

    private fun companyNotFound() =
        NotFoundException(
            code =
                "COMPANY_NOT_FOUND",

            message =
                "The requested company does not exist.",
        )

    private fun employeeNotFound() =
        NotFoundException(
            code =
                "EMPLOYEE_NOT_FOUND",

            message =
                "The requested employee does not exist.",
        )

    private fun com.modules.employee.Employee
            .toAdministratorResponse() =
        CompanyAdministratorResponse(
            employeeId =
                id.toString(),

            companyId =
                companyId.toString(),

            employeeNumber =
                employeeNumber,

            firstName =
                firstName,

            lastName =
                lastName,

            email =
                email,

            status =
                status.name,

            accessStatus =
                accessStatus.name,
        )
}