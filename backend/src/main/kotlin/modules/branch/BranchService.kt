package com.modules.branch

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import java.util.UUID

class BranchService(
    private val repository:
    BranchRepository,

    private val branchScopeService:
    BranchScopeService,
) {

    suspend fun create(
        companyId: UUID,
        request: CreateBranchRequest,
    ): BranchResponse {

        val code =
            request.code
                .trim()
                .uppercase()

        val name =
            request.name.trim()

        if (code.isBlank()) {
            throw ValidationException(
                message =
                    "Branch code is required.",
            )
        }

        if (name.isBlank()) {
            throw ValidationException(
                message =
                    "Branch name is required.",
            )
        }

        if (
            repository.findByCode(
                companyId = companyId,
                code = code,
            ) != null
        ) {
            throw ConflictException(
                code =
                    "BRANCH_CODE_ALREADY_EXISTS",
                message =
                    "A branch with this code already exists.",
            )
        }

        return repository.create(
            companyId = companyId,
            code = code,
            name = name,
        ).toResponse()
    }

    suspend fun findAll(
        companyId: UUID,
        employeeId: UUID,
    ): List<BranchResponse> {

        /*
         * Resolve the effective Branch Scope.
         *
         * SUPER_ADMIN:
         * all Branches of the selected Company.
         *
         * TENANT_ADMINISTRATOR:
         * all Branches of their Company.
         *
         * Other employees:
         * explicit employee_branch_access.
         */
        val accessibleBranchIds =
            branchScopeService
                .findAccessibleBranchIds(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,
                )
                .toSet()

        if (accessibleBranchIds.isEmpty()) {
            return emptyList()
        }

        /*
         * Keep the existing repository query
         * and filter using the effective
         * Branch Scope.
         */
        return repository
            .findAllByCompany(
                companyId
            )
            .filter {
                it.id in accessibleBranchIds
            }
            .map {
                it.toResponse()
            }
    }

    suspend fun findById(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID,
    ): BranchResponse {

        val branch =
            repository
                .findByIdAndCompany(
                    id = branchId,
                    companyId = companyId,
                )
                ?: throw branchNotFound()

        requireBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = branch.id,
        )

        return branch.toResponse()
    }

    suspend fun update(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID,
        request: UpdateBranchRequest,
    ): BranchResponse {

        val current =
            repository
                .findByIdAndCompany(
                    id = branchId,
                    companyId = companyId,
                )
                ?: throw branchNotFound()

        /*
         * Do not allow access to a Branch
         * outside the employee's effective
         * Branch Scope.
         */
        requireBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = current.id,
        )

        if (
            request.code == null &&
            request.name == null
        ) {
            throw ValidationException(
                message =
                    "At least one field must be provided.",
            )
        }

        val code =
            request.code
                ?.trim()
                ?.uppercase()

        val name =
            request.name
                ?.trim()

        if (
            code != null &&
            code.isBlank()
        ) {
            throw ValidationException(
                message =
                    "Branch code cannot be blank.",
            )
        }

        if (
            name != null &&
            name.isBlank()
        ) {
            throw ValidationException(
                message =
                    "Branch name cannot be blank.",
            )
        }

        if (
            code != null &&
            code != current.code
        ) {
            val existing =
                repository.findByCode(
                    companyId =
                        companyId,

                    code =
                        code,
                )

            if (
                existing != null &&
                existing.id != branchId
            ) {
                throw ConflictException(
                    code =
                        "BRANCH_CODE_ALREADY_EXISTS",
                    message =
                        "A branch with this code already exists.",
                )
            }
        }

        return repository.update(
            id = branchId,
            companyId = companyId,
            code = code,
            name = name,
        )
            ?.toResponse()
            ?: throw branchNotFound()
    }

    private suspend fun requireBranchAccess(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID,
    ) {

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,

                    branchId =
                        branchId,
                )

        if (!hasAccess) {
            /*
             * Return 404 instead of 403
             * so Branches outside the
             * employee's scope are not
             * disclosed.
             */
            throw branchNotFound()
        }
    }

    private fun branchNotFound() =
        NotFoundException(
            code =
                "BRANCH_NOT_FOUND",
            message =
                "The requested branch does not exist.",
        )
}