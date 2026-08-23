package com.modules.employee

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.company.CompanyRepository
import java.util.UUID

class EmployeeService(
    private val repository: EmployeeRepository,
    private val companyRepository: CompanyRepository,
) {

    suspend fun create(request: CreateEmployeeRequest): Employee {
        val companyId = request.companyId.toUUID()
            ?: throw ValidationException(
                message = "Invalid company ID.",
                details = mapOf("companyId" to "invalid_format")
            )

        // The employee cannot exist without a valid company.
        companyRepository.findById(companyId)
            ?: throw NotFoundException(
                code = "COMPANY_NOT_FOUND",
                message = "The requested company does not exist."
            )

        val employeeNumber = request.employeeNumber.trim()
        val firstName = request.firstName.trim()
        val lastName = request.lastName.trim()
        val email = request.email
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }

        val phone = request.phone
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        validateEmployeeNumber(employeeNumber)
        validateName(firstName, "firstName")
        validateName(lastName, "lastName")

        if (email != null) {
            validateEmail(email)
        }

        if (
            repository.findByEmployeeNumber(
                companyId,
                employeeNumber
            ) != null
        ) {
            throw ConflictException(
                code = "EMPLOYEE_NUMBER_ALREADY_EXISTS",
                message = "An employee with this employee number already exists."
            )
        }

        if (
            email != null &&
            repository.findByEmail(companyId, email) != null
        ) {
            throw ConflictException(
                code = "EMPLOYEE_EMAIL_ALREADY_EXISTS",
                message = "An employee with this email already exists."
            )
        }

        return repository.create(
            companyId = companyId,
            employeeNumber = employeeNumber,
            firstName = firstName,
            lastName = lastName,
            email = email,
            phone = phone,
        )
    }

    suspend fun findById(id: UUID): Employee =
        repository.findById(id)
            ?: throw NotFoundException(
                code = "EMPLOYEE_NOT_FOUND",
                message = "The requested employee does not exist."
            )

    suspend fun findAllByCompany(
        companyId: UUID
    ): List<Employee> {

        companyRepository.findById(companyId)
            ?: throw NotFoundException(
                code = "COMPANY_NOT_FOUND",
                message = "The requested company does not exist."
            )

        return repository.findAllByCompany(companyId)
    }

    suspend fun update(
        id: UUID,
        request: UpdateEmployeeRequest,
    ): Employee {

        val current = findById(id)

        if (
            request.employeeNumber == null &&
            request.firstName == null &&
            request.lastName == null &&
            request.email == null &&
            request.phone == null &&
            request.status == null
        ) {
            throw ValidationException(
                message = "At least one field must be provided."
            )
        }

        val employeeNumber =
            request.employeeNumber?.trim()

        val firstName =
            request.firstName?.trim()

        val lastName =
            request.lastName?.trim()

        val email =
            request.email
                ?.trim()
                ?.lowercase()
                ?.takeIf { it.isNotEmpty() }

        val phone =
            request.phone
                ?.trim()
                ?.takeIf { it.isNotEmpty() }

        employeeNumber?.let {
            validateEmployeeNumber(it)

            val existing =
                repository.findByEmployeeNumber(
                    current.companyId,
                    it
                )

            if (existing != null && existing.id != id) {
                throw ConflictException(
                    code = "EMPLOYEE_NUMBER_ALREADY_EXISTS",
                    message = "An employee with this employee number already exists."
                )
            }
        }

        firstName?.let {
            validateName(it, "firstName")
        }

        lastName?.let {
            validateName(it, "lastName")
        }

        email?.let {
            validateEmail(it)

            val existing =
                repository.findByEmail(
                    current.companyId,
                    it
                )

            if (existing != null && existing.id != id) {
                throw ConflictException(
                    code = "EMPLOYEE_EMAIL_ALREADY_EXISTS",
                    message = "An employee with this email already exists."
                )
            }
        }

        val status = request.status?.let {
            try {
                EmployeeStatus.valueOf(it.uppercase())
            } catch (_: IllegalArgumentException) {
                throw ValidationException(
                    message = "Invalid employee status.",
                    details = mapOf(
                        "status" to "invalid_value"
                    )
                )
            }
        }

        return repository.update(
            id = id,
            employeeNumber = employeeNumber,
            firstName = firstName,
            lastName = lastName,
            email = email,
            phone = phone,
            status = status,
        ) ?: throw NotFoundException(
            code = "EMPLOYEE_NOT_FOUND",
            message = "The requested employee does not exist."
        )
    }

    private fun validateEmployeeNumber(value: String) {
        if (value.isBlank()) {
            throw ValidationException(
                message = "Employee number is required.",
                details = mapOf(
                    "employeeNumber" to "required"
                )
            )
        }

        if (value.length > 50) {
            throw ValidationException(
                message = "Employee number is too long.",
                details = mapOf(
                    "employeeNumber" to "max_length"
                )
            )
        }
    }

    private fun validateName(
        value: String,
        field: String,
    ) {
        if (value.isBlank()) {
            throw ValidationException(
                message = "Employee name is required.",
                details = mapOf(
                    field to "required"
                )
            )
        }

        if (value.length > 100) {
            throw ValidationException(
                message = "Employee name is too long.",
                details = mapOf(
                    field to "max_length"
                )
            )
        }
    }

    private fun validateEmail(value: String) {
        if (!EMAIL_REGEX.matches(value)) {
            throw ValidationException(
                message = "Invalid email address.",
                details = mapOf(
                    "email" to "invalid_format"
                )
            )
        }
    }

    private fun String.toUUID(): UUID? =
        try {
            UUID.fromString(this)
        } catch (_: IllegalArgumentException) {
            null
        }

    companion object {
        private val EMAIL_REGEX =
            Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}