package com.modules.dev

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.auth.CredentialsRepository
import com.modules.branch.BranchRepository
import com.modules.company.CompanyRepository
import com.modules.employee.CreateEmployeeRequest
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeService
import com.modules.employee.branchaccess.EmployeeBranchAccessRepository
import com.security.PasswordHasher
import net.datafaker.Faker
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

/**
 * Development-only helper that creates realistic employees for manual testing.
 *
 * This service must only be exposed from development routes. It intentionally
 * creates login-enabled users that share a known test password.
 */
class DevelopmentEmployeeSeederService(
    private val companyRepository: CompanyRepository,
    private val branchRepository: BranchRepository,
    private val employeeService: EmployeeService,
    private val employeeRepository: EmployeeRepository,
    private val branchAccessRepository: EmployeeBranchAccessRepository,
    private val credentialsRepository: CredentialsRepository,
    private val passwordHasher: PasswordHasher,
) {

    private val faker =
        Faker(
            Locale.US,
        )

    /**
     * Creates a fixed batch of test employees for the requested company.
     *
     * Each employee:
     * - receives realistic fake identity/contact information;
     * - is configured as an hourly employee;
     * - receives one random Branch Access assignment;
     * - receives the shared test password;
     * - has mobile login access enabled.
     */
    suspend fun seed(
        companyId: UUID,
    ): DevelopmentEmployeeSeedResponse {

        companyRepository
            .findById(
                companyId,
            )
            ?: throw NotFoundException(
                code =
                    "COMPANY_NOT_FOUND",
                message =
                    "The requested company does not exist.",
            )

        val branches =
            branchRepository
                .findAllByCompany(
                    companyId,
                )

        if (branches.isEmpty()) {
            throw ValidationException(
                message =
                    "The company must have at least one branch before test employees can be generated.",
                details =
                    mapOf(
                        "branches" to
                                "required",
                    ),
            )
        }

        /*
         * Hash the shared password once per request instead of repeating the
         * expensive Argon2 operation for every generated employee.
         */
        val passwordHash =
            passwordHasher.hash(
                TEST_PASSWORD,
            )

        val employees =
            buildList {

                repeat(EMPLOYEE_COUNT) {

                    val firstName =
                        faker
                            .name()
                            .firstName()
                            .trim()

                    val lastName =
                        faker
                            .name()
                            .lastName()
                            .trim()

                    /*
                     * UUID suffixes guarantee uniqueness across repeated seed
                     * calls even when Datafaker returns the same person name.
                     */
                    val uniqueSuffix =
                        UUID.randomUUID()
                            .toString()
                            .replace(
                                "-",
                                "",
                            )
                            .take(10)
                            .lowercase()

                    val employeeNumber =
                        "TEST-$uniqueSuffix"
                            .uppercase()

                    val email =
                        buildEmail(
                            firstName =
                                firstName,
                            lastName =
                                lastName,
                            suffix =
                                uniqueSuffix,
                        )

                    val phone =
                        faker
                            .phoneNumber()
                            .phoneNumber()
                            .trim()
                            .takeIf {
                                it.isNotBlank()
                            }

                    val hourlyRate =
                        randomHourlyRate()

                    val employee =
                        employeeService
                            .create(
                                companyId =
                                    companyId,
                                request =
                                    CreateEmployeeRequest(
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
                                            "HOURLY",
                                        salaryAmount =
                                            null,
                                        payFrequency =
                                            null,
                                        hourlyRate =
                                            hourlyRate.toPlainString(),
                                        socialSecurityNumber =
                                            null,
                                    ),
                            )

                    val branch =
                        branches.random()

                    /*
                     * Test employees receive exactly one randomly selected
                     * Branch Access assignment.
                     */
                    branchAccessRepository
                        .replace(
                            companyId =
                                companyId,
                            employeeId =
                                employee.id,
                            branchIds =
                                listOf(
                                    branch.id,
                                ),
                        )

                    /*
                     * The password is deliberately fixed for local/manual
                     * testing. Only the hash is stored in the database.
                     */
                    credentialsRepository
                        .create(
                            employeeId =
                                employee.id,
                            passwordHash =
                                passwordHash,
                        )

                    /*
                     * Employee login checks accessStatus. ACTIVE means the
                     * generated employee can immediately sign in to mobile.
                     */
                    employeeRepository
                        .updateAccessStatus(
                            id =
                                employee.id,
                            accessStatus =
                                EmployeeAccessStatus.ACTIVE,
                        )

                    add(
                        DevelopmentSeededEmployeeResponse(
                            id =
                                employee.id.toString(),
                            employeeNumber =
                                employee.employeeNumber,
                            firstName =
                                employee.firstName,
                            lastName =
                                employee.lastName,
                            email =
                                email,
                            phone =
                                phone,
                            branchId =
                                branch.id.toString(),
                            hourlyRate =
                                hourlyRate.toPlainString(),
                        )
                    )
                }
            }

        return DevelopmentEmployeeSeedResponse(
            companyId =
                companyId.toString(),
            createdCount =
                employees.size,
            mobileAccessEnabled =
                true,
            employees =
                employees,
        )
    }

    private fun buildEmail(
        firstName: String,
        lastName: String,
        suffix: String,
    ): String {

        val localPart =
            "$firstName.$lastName"
                .lowercase()
                .replace(
                    NON_EMAIL_CHARACTER_REGEX,
                    "",
                )
                .trim('.')
                .take(45)
                .ifBlank {
                    "employee"
                }

        /*
         * example.test is intentionally non-production and cannot accidentally
         * deliver mail to a real employee.
         */
        return "$localPart.$suffix@example.test"
    }

    private fun randomHourlyRate(): BigDecimal =
        BigDecimal
            .valueOf(
                Random.nextDouble(
                    MIN_HOURLY_RATE,
                    MAX_HOURLY_RATE,
                )
            )
            .setScale(
                2,
                RoundingMode.HALF_UP,
            )

    companion object {

        const val EMPLOYEE_COUNT =
            50

        const val TEST_PASSWORD =
            "PasswordForTest123!"

        private const val MIN_HOURLY_RATE =
            18.0

        private const val MAX_HOURLY_RATE =
            35.0

        private val NON_EMAIL_CHARACTER_REGEX =
            Regex(
                "[^a-z0-9.]",
            )
    }
}
