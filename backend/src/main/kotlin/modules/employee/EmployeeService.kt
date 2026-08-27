package com.modules.employee

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchScopeService
import com.modules.company.CompanyRepository
import com.modules.employee.branchaccess.EmployeeBranchAccessRepository
import com.security.FieldEncryptionService
import java.math.BigDecimal
import java.util.UUID

class EmployeeService(
    private val repository: EmployeeRepository,
    private val companyRepository: CompanyRepository,
    private val fieldEncryptionService:
    FieldEncryptionService,
    private val branchAccessRepository:
    EmployeeBranchAccessRepository,
    private val branchScopeService:
    BranchScopeService,
) {

    suspend fun create(
        companyId: UUID,
        request: CreateEmployeeRequest,
    ): Employee {

        /*
         * The employee cannot exist
         * without a valid Company.
         */
        companyRepository.findById(
            companyId
        ) ?: throw NotFoundException(
            code =
                "COMPANY_NOT_FOUND",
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
                ?.takeIf {
                    it.isNotEmpty()
                }

        val phone =
            request.phone
                ?.trim()
                ?.takeIf {
                    it.isNotEmpty()
                }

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
            payType =
                payType,

            salaryAmount =
                salaryAmount,

            payFrequency =
                payFrequency,

            hourlyRate =
                hourlyRate,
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

        /*
         * Keep the created Employee available
         * so the onboarding / invitation flow
         * can be attached here afterwards.
         */
        val employee =
            repository.create(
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
                    phone,

                payType =
                    payType,

                salaryAmount =
                    salaryAmount,

                payFrequency =
                    payFrequency,

                hourlyRate =
                    hourlyRate,

                ssnEncrypted =
                    ssnEncrypted,

                ssnLast4 =
                    ssnLast4,
            )

        return employee
    }

    suspend fun findById(
        companyId: UUID,
        currentEmployeeId: UUID,
        id: UUID,
    ): Employee {

        val employee =
            repository.findById(
                id
            )
                ?: throw employeeNotFound()

        if (
            employee.companyId !=
            companyId
        ) {
            throw employeeNotFound()
        }

        /*
         * An employee can always access
         * their own Employee record.
         */
        if (
            id ==
            currentEmployeeId
        ) {
            return employee
        }

        requireEmployeeAccess(
            companyId =
                companyId,

            currentEmployeeId =
                currentEmployeeId,

            targetEmployeeId =
                id,
        )

        return employee
    }

    suspend fun findAllByCompany(
        companyId: UUID,
        currentEmployeeId: UUID,
    ): List<Employee> {

        companyRepository.findById(
            companyId
        ) ?: throw NotFoundException(
            code =
                "COMPANY_NOT_FOUND",
            message =
                "The requested company does not exist.",
        )

        /*
         * SUPER_ADMIN and
         * TENANT_ADMINISTRATOR have
         * complete Employee visibility
         * inside the selected Company.
         *
         * This intentionally includes
         * employees that do not have
         * Branch Access assigned yet.
         */
        val hasFullCompanyAccess =
            branchScopeService
                .hasFullCompanyAccess(
                    companyId =
                        companyId,

                    employeeId =
                        currentEmployeeId,
                )

        if (
            hasFullCompanyAccess
        ) {
            return repository
                .findAllByCompany(
                    companyId
                )
        }

        /*
         * Normal employees only see
         * employees belonging to one
         * or more Branches inside their
         * effective Branch Scope.
         */
        val branchIds =
            branchScopeService
                .findAccessibleBranchIds(
                    companyId =
                        companyId,

                    employeeId =
                        currentEmployeeId,
                )

        val employeeIds =
            branchAccessRepository
                .findEmployeeIdsByBranches(
                    companyId =
                        companyId,

                    branchIds =
                        branchIds,
                )

        return repository
            .findAllByCompanyAndIds(
                companyId =
                    companyId,

                employeeIds =
                    employeeIds,

                includeEmployeeId =
                    currentEmployeeId,
            )
    }

    suspend fun update(
        companyId: UUID,
        currentEmployeeId: UUID,
        id: UUID,
        request: UpdateEmployeeRequest,
    ): Employee {

        val current =
            findById(
                companyId =
                    companyId,

                currentEmployeeId =
                    currentEmployeeId,

                id =
                    id,
            )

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
            validateEmployeeNumber(
                it
            )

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
            validateEmail(
                it
            )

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
         * If payType is omitted,
         * keep the current pay type.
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

        when (
            finalPayType
        ) {

            EmployeePayType.SALARY -> {

                /*
                 * Salary employees must not
                 * retain an hourly rate.
                 */
                finalHourlyRate =
                    null

                if (
                    request.salaryAmount !=
                    null
                ) {
                    finalSalaryAmount =
                        parseMoney(
                            request.salaryAmount,
                            "salaryAmount",
                        )
                }

                if (
                    request.payFrequency !=
                    null
                ) {
                    finalPayFrequency =
                        parsePayFrequency(
                            request.payFrequency
                        )
                }

                if (
                    finalSalaryAmount ==
                    null
                ) {
                    throw ValidationException(
                        message =
                            "Salary employees require salaryAmount.",
                    )
                }

                if (
                    finalPayFrequency ==
                    null
                ) {
                    throw ValidationException(
                        message =
                            "Salary employees require payFrequency.",
                    )
                }
            }

            EmployeePayType.HOURLY -> {

                /*
                 * Hourly employees must not
                 * retain salary values.
                 */
                finalSalaryAmount =
                    null

                finalPayFrequency =
                    null

                if (
                    request.hourlyRate !=
                    null
                ) {
                    finalHourlyRate =
                        parseMoney(
                            request.hourlyRate,
                            "hourlyRate",
                        )
                }

                if (
                    finalHourlyRate ==
                    null
                ) {
                    throw ValidationException(
                        message =
                            "Hourly employees require hourlyRate.",
                    )
                }
            }

            null -> {
                finalSalaryAmount =
                    null

                finalPayFrequency =
                    null

                finalHourlyRate =
                    null
            }
        }

        validateCompensation(
            payType =
                finalPayType,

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
            normalizedSsn
                ?.takeLast(4)

        return repository.update(
            id =
                id,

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

    suspend fun findAllByBranch(
        companyId: UUID,
        currentEmployeeId: UUID,
        branchId: UUID,
    ): List<Employee> {

        /*
         * First resolve the employees that
         * belong to the requested Branch.
         */
        val branchEmployeeIds =
            branchAccessRepository
                .findEmployeeIdsByBranches(
                    companyId =
                        companyId,

                    branchIds =
                        listOf(
                            branchId,
                        ),
                )

        if (
            branchEmployeeIds.isEmpty()
        ) {
            return emptyList()
        }

        /*
         * Keep the same employee visibility
         * rules used by the normal employee
         * listing.
         */
        val visibleEmployees =
            findAllByCompany(
                companyId =
                    companyId,

                currentEmployeeId =
                    currentEmployeeId,
            )

        val branchEmployeeIdSet =
            branchEmployeeIds.toSet()

        return visibleEmployees
            .filter { employee ->

                employee.id in
                        branchEmployeeIdSet
            }
    }

    private fun validateEmployeeNumber(
        value: String,
    ) {
        if (
            value.isBlank()
        ) {
            throw ValidationException(
                message =
                    "Employee number is required.",
                details = mapOf(
                    "employeeNumber" to
                            "required"
                ),
            )
        }

        if (
            value.length > 50
        ) {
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
        if (
            value.isBlank()
        ) {
            throw ValidationException(
                message =
                    "Employee name is required.",
                details = mapOf(
                    field to
                            "required"
                ),
            )
        }

        if (
            value.length > 100
        ) {
            throw ValidationException(
                message =
                    "Employee name is too long.",
                details = mapOf(
                    field to
                            "max_length"
                ),
            )
        }
    }

    private fun validateEmail(
        value: String,
    ) {
        if (
            !EMAIL_REGEX.matches(
                value
            )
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

        if (
            value.isNullOrBlank()
        ) {
            return null
        }

        return try {
            EmployeePayType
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
                    "Invalid pay type.",
            )
        }
    }

    private fun parsePayFrequency(
        value: String?,
    ): EmployeePayFrequency? {

        if (
            value.isNullOrBlank()
        ) {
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

        if (
            value.isNullOrBlank()
        ) {
            return null
        }

        return try {
            EmployeeStatus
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

        when (
            payType
        ) {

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

        if (
            value.isNullOrBlank()
        ) {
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

        if (
            value.isNullOrBlank()
        ) {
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
            amount <
            BigDecimal.ZERO
        ) {
            throw ValidationException(
                message =
                    "$field cannot be negative.",
            )
        }

        return amount
    }

    private suspend fun requireEmployeeAccess(
        companyId: UUID,
        currentEmployeeId: UUID,
        targetEmployeeId: UUID,
    ) {

        /*
         * An employee can always access
         * their own record.
         */
        if (
            currentEmployeeId ==
            targetEmployeeId
        ) {
            return
        }

        /*
         * SUPER_ADMIN and
         * TENANT_ADMINISTRATOR can access
         * every Employee inside the
         * selected Company.
         */
        val hasFullCompanyAccess =
            branchScopeService
                .hasFullCompanyAccess(
                    companyId =
                        companyId,

                    employeeId =
                        currentEmployeeId,
                )

        if (
            hasFullCompanyAccess
        ) {
            return
        }

        /*
         * Normal employees use their
         * effective Branch Scope.
         */
        val currentBranchIds =
            branchScopeService
                .findAccessibleBranchIds(
                    companyId =
                        companyId,

                    employeeId =
                        currentEmployeeId,
                )

        if (
            currentBranchIds.isEmpty()
        ) {
            throw employeeNotFound()
        }

        /*
         * Target employees continue using
         * their explicitly assigned
         * Branch Access.
         */
        val targetBranchIds =
            branchAccessRepository
                .findBranchIdsByEmployee(
                    companyId =
                        companyId,

                    employeeId =
                        targetEmployeeId,
                )

        val hasSharedBranch =
            targetBranchIds.any {
                it in currentBranchIds
            }

        if (
            !hasSharedBranch
        ) {
            /*
             * Return 404 instead of 403
             * so employees outside the
             * current Branch Scope are
             * not disclosed.
             */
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

    companion object {

        private val EMAIL_REGEX =
            Regex(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
            )
    }
}