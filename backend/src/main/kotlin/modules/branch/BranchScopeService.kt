package com.modules.branch

import com.common.NotFoundException
import com.modules.authorization.SystemRoleService
import com.modules.employee.branchaccess.EmployeeBranchAccessRepository
import java.util.UUID

class BranchScopeService(
    private val branchRepository:
    BranchRepository,

    private val branchAccessRepository:
    EmployeeBranchAccessRepository,

    private val systemRoleService:
    SystemRoleService,
) {

    suspend fun findAccessibleBranchIds(
        companyId: UUID,
        employeeId: UUID,
    ): List<UUID> {

        /*
         * SUPER_ADMIN has access to every
         * Branch in the currently selected
         * Company.
         */
        if (
            systemRoleService
                .isSuperAdmin(
                    employeeId
                )
        ) {
            return findAllCompanyBranchIds(
                companyId
            )
        }

        /*
         * TENANT_ADMINISTRATOR has access
         * to every Branch inside their
         * own Company.
         */
        if (
            systemRoleService
                .isTenantAdministrator(
                    companyId = companyId,
                    employeeId = employeeId,
                )
        ) {
            return findAllCompanyBranchIds(
                companyId
            )
        }

        /*
         * All other employees use their
         * explicitly assigned Branch Access.
         */
        return branchAccessRepository
            .findBranchIdsByEmployee(
                companyId = companyId,
                employeeId = employeeId,
            )
    }

    suspend fun hasAccess(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID,
    ): Boolean {

        val branch =
            branchRepository
                .findByIdAndCompany(
                    id = branchId,
                    companyId = companyId,
                )
                ?: return false

        val accessibleBranchIds =
            findAccessibleBranchIds(
                companyId = companyId,
                employeeId = employeeId,
            )

        return branch.id in
                accessibleBranchIds
    }

    suspend fun requireAccess(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID,
    ) {

        if (
            !hasAccess(
                companyId = companyId,
                employeeId = employeeId,
                branchId = branchId,
            )
        ) {
            throw NotFoundException(
                code =
                    "BRANCH_NOT_FOUND",
                message =
                    "The requested branch does not exist.",
            )
        }
    }

    suspend fun hasFullCompanyAccess(
        companyId: UUID,
        employeeId: UUID,
    ): Boolean {

        if (
            systemRoleService
                .isSuperAdmin(
                    employeeId
                )
        ) {
            return true
        }

        return systemRoleService
            .isTenantAdministrator(
                companyId = companyId,
                employeeId = employeeId,
            )
    }

    private suspend fun findAllCompanyBranchIds(
        companyId: UUID,
    ): List<UUID> =
        branchRepository
            .findAllByCompany(
                companyId
            )
            .map {
                it.id
            }
}