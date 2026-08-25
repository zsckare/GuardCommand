package com.modules.employee.branchaccess

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchRepository
import com.modules.employee.EmployeeRepository
import java.util.UUID

class EmployeeBranchAccessService(
    private val repository:
    EmployeeBranchAccessRepository,
    private val employeeRepository:
    EmployeeRepository,
    private val branchRepository:
    BranchRepository,
) {

    suspend fun findByEmployee(
        companyId: UUID,
        currentEmployeeId: UUID,
        employeeId: UUID,
    ): EmployeeBranchAccessResponse {

        validateEmployee(
            companyId = companyId,
            employeeId = employeeId,
        )

        /*
         * Employees can always inspect their
         * own Branch Access.
         */
        if (
            currentEmployeeId !=
            employeeId
        ) {
            requireSharedBranchAccess(
                companyId = companyId,
                currentEmployeeId =
                    currentEmployeeId,
                targetEmployeeId =
                    employeeId,
            )
        }

        val branchIds =
            repository
                .findBranchIdsByEmployee(
                    companyId = companyId,
                    employeeId = employeeId,
                )

        return EmployeeBranchAccessResponse(
            branchIds =
                branchIds.map {
                    it.toString()
                },
        )
    }

    suspend fun replace(
        companyId: UUID,
        currentEmployeeId: UUID,
        employeeId: UUID,
        request:
        UpdateEmployeeBranchAccessRequest,
    ): EmployeeBranchAccessResponse {

        validateEmployee(
            companyId = companyId,
            employeeId = employeeId,
        )

        /*
         * The current employee must also
         * belong to this Company.
         */
        validateEmployee(
            companyId = companyId,
            employeeId =
                currentEmployeeId,
        )

        val requestedBranchIds =
            request.branchIds
                .map {
                    it.toUUIDOrThrow(
                        "branchIds"
                    )
                }
                .distinct()

        /*
         * First make sure every requested
         * Branch belongs to this Company.
         */
        requestedBranchIds
            .forEach { branchId ->

                branchRepository
                    .findByIdAndCompany(
                        id = branchId,
                        companyId =
                            companyId,
                    )
                    ?: throw NotFoundException(
                        code =
                            "BRANCH_NOT_FOUND",
                        message =
                            "One or more requested branches do not exist.",
                    )
            }

        val currentEmployeeBranchIds =
            repository
                .findBranchIdsByEmployee(
                    companyId = companyId,
                    employeeId =
                        currentEmployeeId,
                )

        /*
         * A user cannot grant Branch Access
         * that they do not have themselves.
         */
        val containsUnauthorizedBranch =
            requestedBranchIds.any {
                it !in currentEmployeeBranchIds
            }

        if (containsUnauthorizedBranch) {
            throw NotFoundException(
                code =
                    "BRANCH_NOT_FOUND",
                message =
                    "One or more requested branches do not exist.",
            )
        }

        if (
            currentEmployeeId !=
            employeeId
        ) {
            val targetBranchIds =
                repository
                    .findBranchIdsByEmployee(
                        companyId = companyId,
                        employeeId =
                            employeeId,
                    )

            /*
             * Existing employees must share
             * at least one Branch with the
             * current employee.
             *
             * A target with no Branch Access
             * is allowed here because this
             * may be the initial assignment
             * immediately after Create Employee.
             */
            if (targetBranchIds.isNotEmpty()) {
                val hasSharedBranch =
                    targetBranchIds.any {
                        it in
                                currentEmployeeBranchIds
                    }

                if (!hasSharedBranch) {
                    throw employeeNotFound()
                }
            }
        }

        val result =
            repository.replace(
                companyId = companyId,
                employeeId = employeeId,
                branchIds =
                    requestedBranchIds,
            )

        return EmployeeBranchAccessResponse(
            branchIds =
                result.map {
                    it.toString()
                },
        )
    }

    private suspend fun requireSharedBranchAccess(
        companyId: UUID,
        currentEmployeeId: UUID,
        targetEmployeeId: UUID,
    ) {
        if (
            currentEmployeeId ==
            targetEmployeeId
        ) {
            return
        }

        val currentBranchIds =
            repository
                .findBranchIdsByEmployee(
                    companyId = companyId,
                    employeeId =
                        currentEmployeeId,
                )

        if (currentBranchIds.isEmpty()) {
            throw employeeNotFound()
        }

        val targetBranchIds =
            repository
                .findBranchIdsByEmployee(
                    companyId = companyId,
                    employeeId =
                        targetEmployeeId,
                )

        val hasSharedBranch =
            targetBranchIds.any {
                it in currentBranchIds
            }

        if (!hasSharedBranch) {
            /*
             * 404 instead of 403 so employees
             * outside the current Branch scope
             * are not disclosed.
             */
            throw employeeNotFound()
        }
    }

    private suspend fun validateEmployee(
        companyId: UUID,
        employeeId: UUID,
    ) {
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
    }

    private fun employeeNotFound() =
        NotFoundException(
            code =
                "EMPLOYEE_NOT_FOUND",
            message =
                "The requested employee does not exist.",
        )

    private fun String.toUUIDOrThrow(
        field: String,
    ): UUID =
        try {
            UUID.fromString(this)
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "$field must contain valid UUIDs.",
            )
        }
}