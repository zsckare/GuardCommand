package com.modules.auth

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.database.dbTransaction
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.security.PasswordHasher
import com.security.SecureTokenGenerator
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class EmailVerificationService(
    private val verificationRepository:
    EmailVerificationRepository,

    private val credentialsRepository:
    CredentialsRepository,

    private val secureTokenGenerator:
    SecureTokenGenerator,

    private val employeeRepository:
    EmployeeRepository,

    private val passwordHasher:
    PasswordHasher,
) {

    suspend fun generate(
        employeeId: UUID,
    ): String {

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
            employee.email
                .isNullOrBlank()
        ) {
            throw ValidationException(
                message =
                    "The employee does not have an email address.",
            )
        }

        /*
         * An invitation is only necessary
         * while the Employee has no
         * credentials.
         */
        if (
            credentialsRepository
                .findByEmployeeId(
                    employeeId
                ) != null
        ) {
            throw ConflictException(
                code =
                    "CREDENTIALS_ALREADY_EXIST",

                message =
                    "Credentials already exist for this employee.",
            )
        }

        /*
         * Only the newest invitation should
         * remain valid.
         */
        verificationRepository
            .invalidateActiveByEmployee(
                employeeId
            )

        val rawToken =
            secureTokenGenerator
                .generate()

        val tokenHash =
            secureTokenGenerator
                .hash(
                    rawToken
                )

        val expiresAt =
            OffsetDateTime
                .now(
                    ZoneOffset.UTC
                )
                .plusHours(24)

        verificationRepository
            .create(
                employeeId =
                    employeeId,

                tokenHash =
                    tokenHash,

                expiresAt =
                    expiresAt,
            )

        return rawToken
    }

    suspend fun acceptInvitation(
        request:
        AcceptInvitationRequest,
    ) {

        val rawToken =
            request.token
                .trim()

        if (
            rawToken.isBlank()
        ) {
            throw invalidToken()
        }

        validatePassword(
            request.password
        )

        val tokenHash =
            secureTokenGenerator
                .hash(
                    rawToken
                )

        val verificationToken =
            verificationRepository
                .findByHash(
                    tokenHash
                )
                ?: throw invalidToken()

        /*
         * Token must still be unused
         * and unexpired.
         */
        if (
            verificationToken.usedAt != null ||
            verificationToken.expiresAt
                .isBefore(
                    Instant.now()
                )
        ) {
            throw invalidToken()
        }

        val employee =
            employeeRepository
                .findById(
                    verificationToken
                        .employeeId
                )
                ?: throw invalidToken()

        if (
            employee.email
                .isNullOrBlank()
        ) {
            throw invalidToken()
        }

        /*
         * The invitation flow must never
         * overwrite existing credentials.
         */
        if (
            credentialsRepository
                .findByEmployeeId(
                    employee.id
                ) != null
        ) {
            throw invalidToken()
        }

        val passwordHash =
            passwordHasher
                .hash(
                    request.password
                )

        /*
         * Accepting an invitation is one
         * atomic authentication operation.
         *
         * Either all three changes succeed:
         *
         * 1. Credentials are created.
         * 2. Invitation token is consumed.
         * 3. Employee access becomes ACTIVE.
         *
         * Or everything is rolled back.
         */
        dbTransaction {

            credentialsRepository
                .createInTransaction(
                    employeeId =
                        employee.id,

                    passwordHash =
                        passwordHash,

                    emailVerified =
                        true,
                )

            val tokenMarkedUsed =
                verificationRepository
                    .markUsedInTransaction(
                        id =
                            verificationToken.id,
                    )

            if (
                !tokenMarkedUsed
            ) {
                throw invalidToken()
            }

            val activatedEmployee =
                employeeRepository
                    .updateAccessStatusInTransaction(
                        id =
                            employee.id,

                        accessStatus =
                            EmployeeAccessStatus.ACTIVE,
                    )

            if (
                activatedEmployee == null
            ) {
                throw invalidToken()
            }
        }
    }

    private fun validatePassword(
        password: String,
    ) {

        if (
            password.length < 12
        ) {
            throw ValidationException(
                message =
                    "Password must contain at least 12 characters.",

                details =
                    mapOf(
                        "password" to
                                "min_length",
                    ),
            )
        }

        if (
            password.length > 128
        ) {
            throw ValidationException(
                message =
                    "Password must not exceed 128 characters.",

                details =
                    mapOf(
                        "password" to
                                "max_length",
                    ),
            )
        }
    }

    private fun invalidToken() =
        ValidationException(
            message =
                "The invitation token is invalid or expired.",
        )
}