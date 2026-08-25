package com.modules.employee

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.company.CompanyRepository
import com.security.FieldEncryptionService
import java.math.BigDecimal
import java.util.UUID

class EmployeeService(
    private val repository: EmployeeRepository,
    private val companyRepository: CompanyRepository,
    private val fieldEncryptionService: FieldEncryptionService,
) {

    suspend fun create(
        companyId: UUID,
        request: CreateEmployeeRequest,
    ): Employee {

        // The employee cannot exist without a valid company.
        companyRepository.findById(companyId)
            ?: throw NotFoundException(
                code = "COMPANY_NOT_FOUND",
                message =
                    "The requested company does not exist.",
            )

        val employeeNumber =
            request.employeeNumber.trim()

        val firstName =
            request.firstName.trim()

        val lastName =
            request.lastName.trim()

        val email =
            request.email
                ?.trim()
                ?.lowercase()
                ?.takeIf { it.isNotEmpty() }

        val phone =
            request.phone
                ?.trim()
                ?.takeIf { it.isNotEmpty() }

        validateEmployeeNumber(
            employeeNumber
        )

        validateName(
            firstName,
            "firstName",
        )

        validateName(
            lastName,
            "lastName",
        )

        val payType =
            parsePayType(
                request.payType
            )

        val salaryAmount =
            parseMoney(
                request.salaryAmount,
                "salaryAmount",
            )

        val hourlyRate =
            parseMoney(
                request.hourlyRate,
                "hourlyRate",
            )

        val payFrequency =
            parsePayFrequency(
                request.payFrequency
            )

        validateCompensation(
            payType = payType,
            salaryAmount = salaryAmount,
            payFrequency = payFrequency,
            hourlyRate = hourlyRate,
        )

        val normalizedSsn =
            normalizeSsn(
                request.socialSecurityNumber
            )

        val ssnEncrypted =
            normalizedSsn?.let {
                fieldEncryptionService
                    .encrypt(it)
            }

        val ssnLast4 =
            normalizedSsn?.takeLast(4)

        if (email != null) {
            validateEmail(email)
        }

        if (
            repository.findByEmployeeNumber(
                companyId,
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
            email != null &&
            repository.findByEmail(
                companyId,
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

        return repository.create(
            companyId = companyId,
            employeeNumber = employeeNumber,
            firstName = firstName,
            lastName = lastName,
            email = email,
            phone = phone,

            payType = payType,
            salaryAmount = salaryAmount,
            payFrequency = payFrequency,
            hourlyRate = hourlyRate,

            ssnEncrypted = ssnEncrypted,
            ssnLast4 = ssnLast4,
        )
    }

    suspend fun findById(
        id: UUID,
    ): Employee =
        repository.findById(id)
            ?: throw NotFoundException(
                code =
                    "EMPLOYEE_NOT_FOUND",
                message =
                    "The requested employee does not exist.",
            )

    suspend fun findAllByCompany(
        companyId: UUID,
    ): List<Employee> {

        companyRepository.findById(
            companyId
        ) ?: throw NotFoundException(
            code = "COMPANY_NOT_FOUND",
            message =
                "The requested company does not exist.",
        )

        return repository
            .findAllByCompany(
                companyId
            )
    }

    suspend fun update(
        id: UUID,
        request: UpdateEmployeeRequest,
    ): Employee {

        val current =
            findById(id)

        if (
            request.employeeNumber == null &&
            request.firstName == null &&
            request.lastName == null &&
            request.email == null &&
            request.phone == null &&
            request.status == null &&
            request.payType == null &&
            request.salaryAmount == null &&
            request.payFrequency == null &&
            request.hourlyRate == null &&
            request.socialSecurityNumber == null
        ) {
            throw ValidationException(
                message =
                    "At least one field must be provided.",
            )
        }

        val employeeNumber =
            request.employeeNumber
                ?.trim()

        val firstName =
            request.firstName
                ?.trim()

        val lastName =
            request.lastName
                ?.trim()

        val email =
            request.email
                ?.trim()
                ?.lowercase()
                ?.takeIf {
                    it.isNotEmpty()
                }

        val phone =
            request.phone
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }

        employeeNumber?.let {
            validateEmployeeNumber(it)

            val existing =
                repository
                    .findByEmployeeNumber(
                        current.companyId,
                        it,
                    )

            if (
                existing != null &&
                existing.id != id
            ) {
                throw ConflictException(
                    code =
                        "EMPLOYEE_NUMBER_ALREADY_EXISTS",
                    message =
                        "An employee with this employee number already exists.",
                )
            }
        }

        firstName?.let {
            validateName(
                it,
                "firstName",
            )
        }

        lastName?.let {
            validateName(
                it,
                "lastName",
            )
        }

        email?.let {
            validateEmail(it)

            val existing =
                repository.findByEmail(
                    current.companyId,
                    it,
                )

            if (
                existing != null &&
                existing.id != id
            ) {
                throw ConflictException(
                    code =
                        "EMPLOYEE_EMAIL_ALREADY_EXISTS",
                    message =
                        "An employee with this email already exists.",
                )
            }
        }

        val status =
            parseStatus(
                request.status
            )

        /*
         * Compensation
         *
         * If payType is omitted, keep
         * the current pay type.
         */
        val requestedPayType =
            request.payType?.let {
                parsePayType(it)
            }

        val finalPayType =
            requestedPayType
                ?: current.payType

        var finalSalaryAmount =
            current.salaryAmount

        var finalPayFrequency =
            current.payFrequency

        var finalHourlyRate =
            current.hourlyRate

        when (finalPayType) {

            EmployeePayType.SALARY -> {

                // Salary employees must not
                // retain an hourly rate.
                finalHourlyRate = null

                if (
                    request.salaryAmount != null
                ) {
                    finalSalaryAmount =
                        parseMoney(
                            request.salaryAmount,
                            "salaryAmount",
                        )
                }

                if (
                    request.payFrequency != null
                ) {
                    finalPayFrequency =
                        parsePayFrequency(
                            request.payFrequency
                        )
                }

                if (
                    finalSalaryAmount == null
                ) {
                    throw ValidationException(
                        message =
                            "Salary employees require salaryAmount.",
                    )
                }

                if (
                    finalPayFrequency == null
                ) {
                    throw ValidationException(
                        message =
                            "Salary employees require payFrequency.",
                    )
                }
            }

            EmployeePayType.HOURLY -> {

                // Hourly employees must not
                // retain salary values.
                finalSalaryAmount = null
                finalPayFrequency = null

                if (
                    request.hourlyRate != null
                ) {
                    finalHourlyRate =
                        parseMoney(
                            request.hourlyRate,
                            "hourlyRate",
                        )
                }

                if (
                    finalHourlyRate == null
                ) {
                    throw ValidationException(
                        message =
                            "Hourly employees require hourlyRate.",
                    )
                }
            }

            null -> {
                finalSalaryAmount = null
                finalPayFrequency = null
                finalHourlyRate = null
            }
        }

        validateCompensation(
            payType = finalPayType,
            salaryAmount =
                finalSalaryAmount,
            payFrequency =
                finalPayFrequency,
            hourlyRate =
                finalHourlyRate,
        )

        /*
         * A null or blank SSN means
         * "do not replace the existing SSN".
         */
        val normalizedSsn =
            normalizeSsn(
                request.socialSecurityNumber
            )

        val ssnEncrypted =
            normalizedSsn?.let {
                fieldEncryptionService
                    .encrypt(it)
            }

        val ssnLast4 =
            normalizedSsn?.takeLast(4)

        return repository.update(
            id = id,

            employeeNumber =
                employeeNumber,

            firstName =
                firstName,

            lastName =
                lastName,

            email =
                email,

            phone =
                phone,

            status =
                status,

            payType =
                finalPayType,

            salaryAmount =
                finalSalaryAmount,

            payFrequency =
                finalPayFrequency,

            hourlyRate =
                finalHourlyRate,

            ssnEncrypted =
                ssnEncrypted,

            ssnLast4 =
                ssnLast4,
        ) ?: throw NotFoundException(
            code =
                "EMPLOYEE_NOT_FOUND",
            message =
                "The requested employee does not exist.",
        )
    }

    private fun validateEmployeeNumber(
        value: String,
    ) {
        if (value.isBlank()) {
            throw ValidationException(
                message =
                    "Employee number is required.",
                details = mapOf(
                    "employeeNumber" to
                            "required"
                ),
            )
        }

        if (value.length > 50) {
            throw ValidationException(
                message =
                    "Employee number is too long.",
                details = mapOf(
                    "employeeNumber" to
                            "max_length"
                ),
            )
        }
    }

    private fun validateName(
        value: String,
        field: String,
    ) {
        if (value.isBlank()) {
            throw ValidationException(
                message =
                    "Employee name is required.",
                details = mapOf(
                    field to "required"
                ),
            )
        }

        if (value.length > 100) {
            throw ValidationException(
                message =
                    "Employee name is too long.",
                details = mapOf(
                    field to "max_length"
                ),
            )
        }
    }

    private fun validateEmail(
        value: String,
    ) {
        if (
            !EMAIL_REGEX.matches(value)
        ) {
            throw ValidationException(
                message =
                    "Invalid email address.",
                details = mapOf(
                    "email" to
                            "invalid_format"
                ),
            )
        }
    }

    private fun parsePayType(
        value: String?,
    ): EmployeePayType? {

        if (value.isNullOrBlank()) {
            return null
        }

        return try {
            EmployeePayType.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid pay type.",
            )
        }
    }

    private fun parsePayFrequency(
        value: String?,
    ): EmployeePayFrequency? {

        if (value.isNullOrBlank()) {
            return null
        }

        return try {
            EmployeePayFrequency
                .valueOf(
                    value
                        .trim()
                        .uppercase()
                )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid pay frequency.",
            )
        }
    }

    private fun parseStatus(
        value: String?,
    ): EmployeeStatus? {

        if (value.isNullOrBlank()) {
            return null
        }

        return try {
            EmployeeStatus.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid employee status.",
                details = mapOf(
                    "status" to
                            "invalid_value"
                ),
            )
        }
    }

    private fun validateCompensation(
        payType: EmployeePayType?,
        salaryAmount: BigDecimal?,
        payFrequency:
        EmployeePayFrequency?,
        hourlyRate: BigDecimal?,
    ) {

        when (payType) {

            EmployeePayType.SALARY -> {

                if (
                    salaryAmount == null ||
                    payFrequency == null
                ) {
                    throw ValidationException(
                        message =
                            "Salary employees require salaryAmount and payFrequency.",
                    )
                }

                if (
                    hourlyRate != null
                ) {
                    throw ValidationException(
                        message =
                            "Salary employees cannot have an hourlyRate.",
                    )
                }
            }

            EmployeePayType.HOURLY -> {

                if (
                    hourlyRate == null
                ) {
                    throw ValidationException(
                        message =
                            "Hourly employees require hourlyRate.",
                    )
                }

                if (
                    salaryAmount != null ||
                    payFrequency != null
                ) {
                    throw ValidationException(
                        message =
                            "Hourly employees cannot have salaryAmount or payFrequency.",
                    )
                }
            }

            null -> {

                if (
                    salaryAmount != null ||
                    payFrequency != null ||
                    hourlyRate != null
                ) {
                    throw ValidationException(
                        message =
                            "Compensation fields require payType.",
                    )
                }
            }
        }
    }

    private fun normalizeSsn(
        value: String?,
    ): String? {

        if (value.isNullOrBlank()) {
            return null
        }

        val normalized =
            value.filter(
                Char::isDigit
            )

        if (
            normalized.length != 9
        ) {
            throw ValidationException(
                message =
                    "Social Security Number must contain exactly 9 digits.",
            )
        }

        return normalized
    }

    private fun parseMoney(
        value: String?,
        field: String,
    ): BigDecimal? {

        if (value.isNullOrBlank()) {
            return null
        }

        val amount =
            try {
                value
                    .trim()
                    .toBigDecimal()
            } catch (
                _: NumberFormatException
            ) {
                throw ValidationException(
                    message =
                        "$field must be a valid amount.",
                )
            }

        if (
            amount < BigDecimal.ZERO
        ) {
            throw ValidationException(
                message =
                    "$field cannot be negative.",
            )
        }

        return amount
    }

    companion object {
        private val EMAIL_REGEX =
            Regex(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
            )
    }
}