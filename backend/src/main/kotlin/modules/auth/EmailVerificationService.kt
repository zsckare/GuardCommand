package com.modules.auth

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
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
                .findById(employeeId)
                ?: throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",

                    message =
                        "The requested employee does not exist.",
                )

        if (employee.email.isNullOrBlank()) {
            throw ValidationException(
                message =
                    "The employee does not have an email address.",
            )
        }

        /*
         * An invitation is only necessary
         * while the employee has no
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

        val rawToken =
            secureTokenGenerator.generate()

        val tokenHash =
            secureTokenGenerator.hash(
                rawToken
            )

        val expiresAt =
            OffsetDateTime
                .now(ZoneOffset.UTC)
                .plusHours(24)

        verificationRepository.create(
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
            request.token.trim()

        if (rawToken.isBlank()) {
            throw invalidToken()
        }

        validatePassword(
            request.password
        )

        val hash =
            secureTokenGenerator.hash(
                rawToken
            )

        val verificationToken =
            verificationRepository
                .findByHash(hash)
                ?: throw invalidToken()

        if (
            verificationToken.usedAt != null ||
            verificationToken.expiresAt
                .isBefore(Instant.now())
        ) {
            throw invalidToken()
        }

        val employee =
            employeeRepository
                .findById(
                    verificationToken.employeeId
                )
                ?: throw invalidToken()

        if (employee.email.isNullOrBlank()) {
            throw invalidToken()
        }

        /*
         * A consumed onboarding flow must
         * never overwrite existing credentials.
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
            passwordHasher.hash(
                request.password
            )

        /*
         * Creating credentials with
         * emailVerified=true makes the
         * invitation itself proof of
         * email ownership.
         */
        credentialsRepository
            .createInTransaction(
                employeeId =
                    employee.id,

                passwordHash =
                    passwordHash,

                emailVerified =
                    true,
            )

        verificationRepository
            .markUsed(
                verificationToken.id
            )

        employeeRepository
            .updateAccessStatus(
                id =
                    employee.id,

                accessStatus =
                    EmployeeAccessStatus.ACTIVE,
            )
    }

    private fun validatePassword(
        password: String,
    ) {

        if (password.length < 12) {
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

        if (password.length > 128) {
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