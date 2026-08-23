package com.modules.auth

import com.common.ValidationException
import com.modules.company.CompanyRepository
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeStatus
import com.security.PasswordHasher

class AuthService(
    private val companyRepository: CompanyRepository,
    private val employeeRepository: EmployeeRepository,
    private val credentialsRepository: CredentialsRepository,
    private val passwordHasher: PasswordHasher,
) {

    suspend fun login(
        request: LoginRequest,
    ): LoginResponse {

        val tenantCode =
            request.tenantCode
                .trim()
                .uppercase()

        val email =
            request.email
                .trim()
                .lowercase()

        if (tenantCode.isBlank() ||
            email.isBlank() ||
            request.password.isBlank()
        ) {
            throw invalidCredentials()
        }

        val company =
            companyRepository.findByTenantCode(tenantCode)
                ?: throw invalidCredentials()

        val employee =
            employeeRepository.findByEmail(
                companyId = company.id,
                email = email,
            ) ?: throw invalidCredentials()

        if (employee.status != EmployeeStatus.ACTIVE) {
            throw invalidCredentials()
        }

        if (employee.accessStatus != EmployeeAccessStatus.ACTIVE) {
            throw invalidCredentials()
        }

        val credentials =
            credentialsRepository.findByEmployeeId(employee.id)
                ?: throw invalidCredentials()

        if (
            !passwordHasher.verify(
                request.password,
                credentials.passwordHash,
            )
        ) {
            throw invalidCredentials()
        }

        return LoginResponse(
            employeeId = employee.id.toString(),
            companyId = company.id.toString(),
            message = "Authentication successful.",
        )
    }

    private fun invalidCredentials() =
        ValidationException(
            message = "Invalid tenant code, email, or password."
        )
}