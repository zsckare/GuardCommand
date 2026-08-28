package com.modules.auth

import com.common.ApiException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.company.CompanyRepository
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.Employee
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeStatus
import com.security.PasswordHasher
import com.security.SecureTokenGenerator
import com.security.TokenService
import io.ktor.http.HttpStatusCode
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class AuthService(
    private val companyRepository:
    CompanyRepository,

    private val employeeRepository:
    EmployeeRepository,

    private val credentialsRepository:
    CredentialsRepository,

    private val passwordHasher:
    PasswordHasher,

    private val sessionRepository:
    SessionRepository,

    private val refreshTokenRepository:
    RefreshTokenRepository,

    private val secureTokenGenerator:
    SecureTokenGenerator,

    private val tokenService:
    TokenService,

    private val authorizationService:
    AuthorizationService,
) {

    suspend fun me(
        employeeId: UUID,
    ): MeResponse {

        val employee =
            employeeRepository
                .findById(
                    employeeId
                )
                ?: throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",
                    message =
                        "The authenticated employee does not exist.",
                )

        /*
         * Do not return an authenticated
         * profile for an employee that is
         * no longer active.
         */
        if (
            employee.status !=
            EmployeeStatus.ACTIVE ||
            employee.accessStatus !=
            EmployeeAccessStatus.ACTIVE
        ) {
            throw UnauthorizedException(
                code =
                    "INVALID_SESSION",
                message =
                    "Session is no longer valid.",
            )
        }

        val permissions =
            authorizationService
                .getPermissions(
                    employeeId
                )
                .sorted()

        return MeResponse(
            employeeId =
                employee.id.toString(),

            companyId =
                employee.companyId
                    .toString(),

            employeeNumber =
                employee.employeeNumber,

            firstName =
                employee.firstName,

            lastName =
                employee.lastName,

            email =
                employee.email,

            permissions =
                permissions,
        )
    }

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

        if (
            tenantCode.isBlank() ||
            email.isBlank() ||
            request.password.isBlank()
        ) {
            throw invalidCredentials()
        }

        val company =
            companyRepository
                .findByTenantCode(
                    tenantCode
                )
                ?: throw invalidCredentials()

        val employee =
            employeeRepository
                .findByEmail(
                    companyId =
                        company.id,

                    email =
                        email,
                )
                ?: throw invalidCredentials()

        /*
         * Employment status and authentication
         * access status are separate concerns.
         *
         * Both must be ACTIVE to log in.
         */
        if (
            employee.status !=
            EmployeeStatus.ACTIVE
        ) {
            throw invalidCredentials()
        }

        if (
            employee.accessStatus !=
            EmployeeAccessStatus.ACTIVE
        ) {
            throw invalidCredentials()
        }

        val credentials =
            credentialsRepository
                .findByEmployeeId(
                    employee.id
                )
                ?: throw invalidCredentials()

        if (
            credentials.emailVerifiedAt ==
            null
        ) {
            throw UnauthorizedException(
                code =
                    "EMAIL_NOT_VERIFIED",
                message =
                    "Email verification is required.",
            )
        }

        if (
            !passwordHasher.verify(
                request.password,
                credentials.passwordHash,
            )
        ) {
            throw invalidCredentials()
        }

        return createLoginResponse(
            employee
        )
    }

    suspend fun employeeLogin(
        request: EmployeeLoginRequest,
    ): LoginResponse {

        val tenantCode =
            request.tenantCode
                .trim()
                .uppercase()

        val employeeNumber =
            request.employeeNumber
                .trim()

        if (
            tenantCode.isBlank() ||
            employeeNumber.isBlank() ||
            request.password.isBlank()
        ) {
            throw invalidEmployeeCredentials()
        }

        val company =
            companyRepository
                .findByTenantCode(
                    tenantCode
                )
                ?: throw invalidEmployeeCredentials()

        val employee =
            employeeRepository
                .findByEmployeeNumber(
                    companyId =
                        company.id,

                    employeeNumber =
                        employeeNumber,
                )
                ?: throw invalidEmployeeCredentials()

        if (
            employee.status !=
            EmployeeStatus.ACTIVE ||
            employee.accessStatus !=
            EmployeeAccessStatus.ACTIVE
        ) {
            throw invalidEmployeeCredentials()
        }

        val credentials =
            credentialsRepository
                .findByEmployeeId(
                    employee.id
                )
                ?: throw invalidEmployeeCredentials()

        if (
            !passwordHasher.verify(
                request.password,
                credentials.passwordHash,
            )
        ) {
            throw invalidEmployeeCredentials()
        }

        return createLoginResponse(
            employee
        )
    }

    suspend fun getEmployeeLoginAccess(
        currentEmployeeId: UUID,
        companyId: UUID,
        employeeId: UUID,
    ): EmployeeLoginAccessResponse {

        authorizationService
            .requirePermission(
                employeeId =
                    currentEmployeeId,

                permission =
                    "employee.update",
            )

        val employee =
            employeeRepository
                .findByIdAndCompany(
                    id = employeeId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",
                    message =
                        "The requested employee does not exist.",
                )

        val company =
            companyRepository
                .findById(
                    companyId
                )
                ?: throw NotFoundException(
                    code =
                        "COMPANY_NOT_FOUND",
                    message =
                        "The company does not exist.",
                )

        val credentials =
            credentialsRepository
                .findByEmployeeId(
                    employee.id
                )

        return EmployeeLoginAccessResponse(
            employeeId =
                employee.id.toString(),

            tenantCode =
                company.tenantCode,

            employeeNumber =
                employee.employeeNumber,

            enabled =
                employee.accessStatus ==
                        EmployeeAccessStatus.ACTIVE,

            passwordConfigured =
                credentials != null,

            passwordChangedAt =
                credentials
                    ?.passwordChangedAt
                    ?.toString(),
        )
    }

    suspend fun setEmployeePassword(
        currentEmployeeId: UUID,
        companyId: UUID,
        employeeId: UUID,
        request: SetPasswordRequest,
    ): EmployeeLoginAccessResponse {

        authorizationService
            .requirePermission(
                employeeId =
                    currentEmployeeId,

                permission =
                    "employee.update",
            )

        val employee =
            employeeRepository
                .findByIdAndCompany(
                    id = employeeId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",
                    message =
                        "The requested employee does not exist.",
                )

        validateEmployeePassword(
            request.password
        )

        val passwordHash =
            passwordHasher.hash(
                request.password
            )

        val existing =
            credentialsRepository
                .findByEmployeeId(
                    employee.id
                )

        if (existing == null) {
            credentialsRepository.create(
                employeeId =
                    employee.id,

                passwordHash =
                    passwordHash,
            )
        } else {
            credentialsRepository.updatePassword(
                employeeId =
                    employee.id,

                passwordHash =
                    passwordHash,
            )
        }

        return getEmployeeLoginAccess(
            currentEmployeeId =
                currentEmployeeId,

            companyId =
                companyId,

            employeeId =
                employeeId,
        )
    }

    suspend fun updateEmployeeLoginAccess(
        currentEmployeeId: UUID,
        companyId: UUID,
        employeeId: UUID,
        request: UpdateEmployeeLoginAccessRequest,
    ): EmployeeLoginAccessResponse {

        authorizationService
            .requirePermission(
                employeeId =
                    currentEmployeeId,

                permission =
                    "employee.update",
            )

        val employee =
            employeeRepository
                .findByIdAndCompany(
                    id = employeeId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",
                    message =
                        "The requested employee does not exist.",
                )

        if (request.enabled) {
            val credentials =
                credentialsRepository
                    .findByEmployeeId(
                        employee.id
                    )

            if (credentials == null) {
                throw ValidationException(
                    message =
                        "Set a password before enabling employee login access.",

                    details =
                        mapOf(
                            "password" to
                                    "required",
                        ),
                )
            }
        }

        employeeRepository
            .updateAccessStatus(
                id =
                    employee.id,

                accessStatus =
                    if (request.enabled) {
                        EmployeeAccessStatus.ACTIVE
                    } else {
                        EmployeeAccessStatus.DISABLED
                    },
            )

        if (!request.enabled) {
            sessionRepository
                .revokeAllByEmployeeId(
                    employee.id
                )
        }

        return getEmployeeLoginAccess(
            currentEmployeeId =
                currentEmployeeId,

            companyId =
                companyId,

            employeeId =
                employeeId,
        )
    }

    suspend fun refresh(
        request: RefreshRequest,
    ): RefreshResponse {

        val rawToken =
            request.refreshToken
                .trim()

        if (
            rawToken.isBlank()
        ) {
            throw UnauthorizedException(
                code =
                    "INVALID_REFRESH_TOKEN",
                message =
                    "Invalid refresh token.",
            )
        }

        val tokenHash =
            secureTokenGenerator
                .hash(
                    rawToken
                )

        val storedToken =
            refreshTokenRepository
                .findByHash(
                    tokenHash
                )
                ?: throw UnauthorizedException(
                    code =
                        "INVALID_REFRESH_TOKEN",
                    message =
                        "Invalid refresh token.",
                )

        val now =
            Instant.now()

        /*
         * Refresh tokens are single-use.
         *
         * Reuse, expiration or revocation
         * invalidates the entire Session.
         */
        if (
            storedToken.usedAt != null ||
            storedToken.revokedAt != null ||
            storedToken.expiresAt
                .isBefore(now)
        ) {
            sessionRepository
                .revoke(
                    storedToken.sessionId
                )

            refreshTokenRepository
                .revokeBySession(
                    storedToken.sessionId
                )

            throw UnauthorizedException(
                code =
                    "INVALID_REFRESH_TOKEN",
                message =
                    "Invalid refresh token.",
            )
        }

        val session =
            sessionRepository
                .findById(
                    storedToken.sessionId
                )
                ?: throw UnauthorizedException(
                    code =
                        "INVALID_SESSION",
                    message =
                        "Session is no longer valid.",
                )

        /*
         * Session itself must remain valid.
         */
        if (
            session.revokedAt != null ||
            session.expiresAt
                .isBefore(now)
        ) {
            refreshTokenRepository
                .revokeBySession(
                    session.id
                )

            throw UnauthorizedException(
                code =
                    "INVALID_SESSION",
                message =
                    "Session is no longer valid.",
            )
        }

        val employee =
            employeeRepository
                .findById(
                    session.employeeId
                )
                ?: run {

                    /*
                     * The Employee disappeared.
                     * Kill the Session entirely.
                     */
                    refreshTokenRepository
                        .revokeBySession(
                            session.id
                        )

                    sessionRepository
                        .revoke(
                            session.id
                        )

                    throw UnauthorizedException(
                        code =
                            "INVALID_SESSION",
                        message =
                            "Session is no longer valid.",
                    )
                }

        /*
         * IMPORTANT:
         *
         * An Employee may have logged in while
         * ACTIVE and later have been suspended
         * or disabled.
         *
         * A refresh token must never allow that
         * Employee to obtain another access token.
         */
        if (
            employee.status !=
            EmployeeStatus.ACTIVE ||
            employee.accessStatus !=
            EmployeeAccessStatus.ACTIVE
        ) {
            refreshTokenRepository
                .revokeBySession(
                    session.id
                )

            sessionRepository
                .revoke(
                    session.id
                )

            throw UnauthorizedException(
                code =
                    "INVALID_SESSION",
                message =
                    "Session is no longer valid.",
            )
        }

        /*
         * Mark the presented refresh token
         * as consumed before issuing another.
         */
        val markedUsed =
            refreshTokenRepository
                .markUsed(
                    storedToken.id
                )

        if (!markedUsed) {
            /*
             * Defensive protection against
             * concurrent refresh token reuse.
             */
            refreshTokenRepository
                .revokeBySession(
                    session.id
                )

            sessionRepository
                .revoke(
                    session.id
                )

            throw UnauthorizedException(
                code =
                    "INVALID_REFRESH_TOKEN",
                message =
                    "Invalid refresh token.",
            )
        }

        val newRawRefreshToken =
            secureTokenGenerator
                .generate()

        val newHash =
            secureTokenGenerator
                .hash(
                    newRawRefreshToken
                )

        val refreshExpiresAt =
            OffsetDateTime
                .now(
                    ZoneOffset.UTC
                )
                .plusDays(30)

        refreshTokenRepository
            .create(
                sessionId =
                    session.id,

                tokenHash =
                    newHash,

                expiresAt =
                    refreshExpiresAt,
            )

        sessionRepository
            .updateLastUsed(
                session.id
            )

        val accessToken =
            tokenService
                .createAccessToken(
                    employeeId =
                        employee.id,

                    companyId =
                        employee.companyId,

                    sessionId =
                        session.id,
                )

        return RefreshResponse(
            accessToken =
                accessToken,

            refreshToken =
                newRawRefreshToken,

            expiresIn =
                tokenService
                    .accessTokenExpiresInSeconds,
        )
    }

    suspend fun logout(
        sessionId: UUID,
    ) {

        /*
         * Revoke every refresh token
         * associated with the Session.
         */
        refreshTokenRepository
            .revokeBySession(
                sessionId
            )

        /*
         * Revoke the Session itself.
         */
        sessionRepository
            .revoke(
                sessionId
            )
    }

    private suspend fun createLoginResponse(
        employee: Employee,
    ): LoginResponse {

        val sessionExpiresAt =
            OffsetDateTime
                .now(
                    ZoneOffset.UTC
                )
                .plusDays(30)

        val session =
            sessionRepository.create(
                employeeId =
                    employee.id,

                expiresAt =
                    sessionExpiresAt,

                ipAddress =
                    null,

                userAgent =
                    null,
            )

        val rawRefreshToken =
            secureTokenGenerator
                .generate()

        val refreshTokenHash =
            secureTokenGenerator
                .hash(
                    rawRefreshToken
                )

        val refreshExpiresAt =
            OffsetDateTime
                .now(
                    ZoneOffset.UTC
                )
                .plusDays(30)

        refreshTokenRepository
            .create(
                sessionId =
                    session.id,

                tokenHash =
                    refreshTokenHash,

                expiresAt =
                    refreshExpiresAt,
            )

        val accessToken =
            tokenService
                .createAccessToken(
                    employeeId =
                        employee.id,

                    companyId =
                        employee.companyId,

                    sessionId =
                        session.id,
                )

        return LoginResponse(
            accessToken =
                accessToken,

            refreshToken =
                rawRefreshToken,

            expiresIn =
                tokenService
                    .accessTokenExpiresInSeconds,
        )
    }

    private fun validateEmployeePassword(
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

    private fun invalidEmployeeCredentials() =
        ValidationException(
            message =
                "Invalid login credentials.",
        )

    private fun invalidCredentials() =
        ValidationException(
            message =
                "Invalid tenant code, email, or password.",
        )
}

class UnauthorizedException(
    code: String =
        "UNAUTHORIZED",

    message: String =
        "Authentication is required.",
) : ApiException(
    HttpStatusCode.Unauthorized,
    code,
    message,
)