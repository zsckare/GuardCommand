package com.modules.auth

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.security.PasswordHasher
import java.util.UUID

class CredentialsService(
    private val credentialsRepository: CredentialsRepository,
    private val employeeRepository: EmployeeRepository,
    private val passwordHasher: PasswordHasher,
) {

    suspend fun createCredentials(
        employeeId: UUID,
        request: SetPasswordRequest,
    ) {
        val employee = employeeRepository.findById(employeeId)
            ?: throw NotFoundException(
                code = "EMPLOYEE_NOT_FOUND",
                message = "The requested employee does not exist."
            )

        if (employee.email == null) {
            throw ValidationException(
                message = "The employee must have an email address before credentials can be created.",
                details = mapOf(
                    "email" to "required"
                )
            )
        }

        if (
            credentialsRepository.findByEmployeeId(employeeId) != null
        ) {
            throw ConflictException(
                code = "CREDENTIALS_ALREADY_EXIST",
                message = "Credentials already exist for this employee."
            )
        }

        validatePassword(request.password)

        val passwordHash =
            passwordHasher.hash(request.password)

        credentialsRepository.create(
            employeeId = employeeId,
            passwordHash = passwordHash,
        )
        credentialsRepository.create(
            employeeId = employeeId,
            passwordHash = passwordHash,
        )

        employeeRepository.updateAccessStatus(
            id = employeeId,
            accessStatus = EmployeeAccessStatus.ACTIVE,
        )
    }

    private fun validatePassword(password: String) {
        if (password.length < 12) {
            throw ValidationException(
                message = "Password must contain at least 12 characters.",
                details = mapOf(
                    "password" to "min_length"
                )
            )
        }

        if (password.length > 128) {
            throw ValidationException(
                message = "Password must not exceed 128 characters.",
                details = mapOf(
                    "password" to "max_length"
                )
            )
        }
    }
}