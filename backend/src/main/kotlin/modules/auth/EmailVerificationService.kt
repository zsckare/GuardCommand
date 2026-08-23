package com.modules.auth

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.employee.EmployeeRepository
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
    private val employeeRepository: EmployeeRepository,
) {

    suspend fun generate(
        employeeId: UUID,
    ): String {

        val employee =
            employeeRepository.findById(employeeId)
                ?: throw NotFoundException(
                    code = "EMPLOYEE_NOT_FOUND",
                    message = "The requested employee does not exist."
                )

        if (employee.email.isNullOrBlank()) {
            throw ValidationException(
                message = "The employee does not have an email address."
            )
        }

        val credentials =
            credentialsRepository.findByEmployeeId(employeeId)
                ?: throw ValidationException(
                    message = "The employee does not have credentials."
                )

        if (credentials.emailVerifiedAt != null) {
            throw ValidationException(
                message = "The employee email is already verified."
            )
        }
        val rawToken =
            secureTokenGenerator.generate()

        val tokenHash =
            secureTokenGenerator.hash(rawToken)

        val expiresAt =
            OffsetDateTime.now(ZoneOffset.UTC)
                .plusHours(24)

        verificationRepository.create(
            employeeId = employeeId,
            tokenHash = tokenHash,
            expiresAt = expiresAt,
        )

        return rawToken
    }

    suspend fun verify(
        request: VerifyEmailRequest,
    ) {
        val rawToken =
            request.token.trim()

        if (rawToken.isBlank()) {
            throw invalidToken()
        }

        val hash =
            secureTokenGenerator.hash(rawToken)

        val verificationToken =
            verificationRepository.findByHash(hash)
                ?: throw invalidToken()

        if (
            verificationToken.usedAt != null ||
            verificationToken.expiresAt
                .isBefore(Instant.now())
        ) {
            throw invalidToken()
        }

        credentialsRepository.markEmailVerified(
            verificationToken.employeeId
        )

        verificationRepository.markUsed(
            verificationToken.id
        )
    }

    private fun invalidToken() =
        ValidationException(
            message =
                "The email verification token is invalid or expired."
        )
}