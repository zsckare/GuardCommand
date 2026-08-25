package com.modules.branch

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import java.util.UUID

class BranchService(
    private val repository: BranchRepository,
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
    ): List<BranchResponse> =
        repository
            .findAllByCompany(
                companyId,
            )
            .map {
                it.toResponse()
            }

    suspend fun findById(
        companyId: UUID,
        branchId: UUID,
    ): BranchResponse =
        repository
            .findByIdAndCompany(
                id = branchId,
                companyId = companyId,
            )
            ?.toResponse()
            ?: throw branchNotFound()

    suspend fun update(
        companyId: UUID,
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
                    companyId = companyId,
                    code = code,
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

    private fun branchNotFound() =
        NotFoundException(
            code =
                "BRANCH_NOT_FOUND",
            message =
                "The requested branch does not exist.",
        )
}