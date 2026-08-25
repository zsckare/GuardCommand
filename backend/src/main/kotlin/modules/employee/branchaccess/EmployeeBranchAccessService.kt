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
        employeeId: UUID,
    ): EmployeeBranchAccessResponse {

        validateEmployee(
            companyId = companyId,
            employeeId = employeeId,
        )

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
        employeeId: UUID,
        request:
        UpdateEmployeeBranchAccessRequest,
    ): EmployeeBranchAccessResponse {

        validateEmployee(
            companyId = companyId,
            employeeId = employeeId,
        )

        val branchIds =
            request.branchIds
                .map {
                    it.toUUIDOrThrow(
                        "branchIds"
                    )
                }
                .distinct()

        branchIds.forEach { branchId ->
            branchRepository
                .findByIdAndCompany(
                    id = branchId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "BRANCH_NOT_FOUND",
                    message =
                        "One or more requested branches do not exist.",
                )
        }

        val result =
            repository.replace(
                companyId = companyId,
                employeeId = employeeId,
                branchIds = branchIds,
            )

        return EmployeeBranchAccessResponse(
            branchIds =
                result.map {
                    it.toString()
                },
        )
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
                ?: throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",
                    message =
                        "The requested employee does not exist.",
                )

        if (
            employee.companyId !=
            companyId
        ) {
            throw NotFoundException(
                code =
                    "EMPLOYEE_NOT_FOUND",
                message =
                    "The requested employee does not exist.",
            )
        }
    }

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