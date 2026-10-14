package com.modules.auth

import com.common.ForbiddenException
import com.common.ApiException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.authorization.AuthorizationService
import com.modules.company.CompanyRepository
import com.modules.company.CompanyStatus
import com.modules.authorization.EmployeeRoleRepository
import com.modules.authorization.SystemRoleService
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

    /**
     * Lists active tenants for a PLATFORM SUPER_ADMIN only.
     * Lista los tenants activos exclusivamente para SUPER_ADMIN global.
     */
    suspend fun listAvailableTenants(employeeId: UUID): AvailableTenantsResponse {
        requirePlatformSuperAdmin(employeeId)
        return AvailableTenantsResponse(
            tenants = companyRepository.findAll()
                .filter { it.status == CompanyStatus.ACTIVE }
                .sortedBy { it.name.lowercase() }
                .map { TenantSummary(it.id.toString(), it.name, it.tenantCode) },
        )
    }

    /**
     * Changes the operational tenant of the current session.
     * Cambia el tenant operativo de la sesión actual.
     *
     * The caller's identity and PLATFORM role are checked server-side.
     * Never accept an employee ID or session ID from the request body.
     */
    suspend fun switchTenant(
        employeeId: UUID,
        sessionId: UUID,
        companyId: UUID,
    ): TenantSwitchResponse {
        val employee = requirePlatformSuperAdmin(employeeId)
        val session = sessionRepository.findById(sessionId)
            ?: throw UnauthorizedException("INVALID_SESSION", "Session is no longer valid.")
        if (session.employeeId != employeeId || session.revokedAt != null ||
            !session.expiresAt.isAfter(Instant.now())) {
            throw UnauthorizedException("INVALID_SESSION", "Session is no longer valid.")
        }
        val target = companyRepository.findById(companyId)
            ?: throw NotFoundException("TENANT_NOT_FOUND", "Tenant not found.")
        if (target.status != CompanyStatus.ACTIVE) {
            throw ValidationException("TENANT_INACTIVE", "The selected tenant is inactive.")
        }

        // Prepare credentials before entering the transaction. Any database failure
        // rolls back the context, refresh-token rotation and audit together.
        // Preparamos credenciales; un fallo revierte todos los cambios atómicamente.
        val rawRefreshToken = secureTokenGenerator.generate()
        val refreshHash = secureTokenGenerator.hash(rawRefreshToken)
        val previousCompanyId = session.activeCompanyId ?: employee.companyId
        val switched = TenantSwitchRepository().switchAtomically(
            sessionId = sessionId,
            employeeId = employeeId,
            previousCompanyId = previousCompanyId,
            targetCompanyId = companyId,
            refreshTokenHash = refreshHash,
            refreshExpiresAt = OffsetDateTime.ofInstant(session.expiresAt, ZoneOffset.UTC),
        )
        if (!switched) {
            throw UnauthorizedException("INVALID_SESSION", "Session changed or is no longer valid.")
        }
        val accessToken = tokenService.createAccessToken(
            employeeId = employee.id,
            companyId = companyId,
            sessionId = sessionId,
        )
        return TenantSwitchResponse(
            accessToken = accessToken,
            refreshToken = rawRefreshToken,
            expiresIn = tokenService.accessTokenExpiresInSeconds,
            companyId = companyId.toString(),
        )
    }

    private suspend fun requirePlatformSuperAdmin(employeeId: UUID): Employee {
        val employee = employeeRepository.findById(employeeId)
            ?: throw UnauthorizedException("INVALID_SESSION", "Session is no longer valid.")
        if (employee.status != EmployeeStatus.ACTIVE ||
            employee.accessStatus != EmployeeAccessStatus.ACTIVE) {
            throw UnauthorizedException("INVALID_SESSION", "Session is no longer valid.")
        }
        if (!SystemRoleService(EmployeeRoleRepository()).isSuperAdmin(employeeId)) {
            throw ForbiddenException("PLATFORM_ADMIN_REQUIRED", "Platform SUPER_ADMIN role required.")
        }
        return employee
    }

    suspend fun me(
        employeeId: UUID,
        companyId: UUID,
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
                companyId.toString(),

            isPlatformSuperAdmin = SystemRoleService(EmployeeRoleRepository()).isSuperAdmin(employeeId),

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

        // Resolve the active tenant from the server-side session, never from a client claim.
        // Resuelve el tenant activo desde la sesión, nunca desde una petición del cliente.
        val activeCompanyId = session.activeCompanyId ?: employee.companyId
        if (activeCompanyId != employee.companyId) {
            val isPlatformAdmin = SystemRoleService(EmployeeRoleRepository())
                .isSuperAdmin(employee.id)
            val target = companyRepository.findById(activeCompanyId)
            if (!isPlatformAdmin || target?.status != CompanyStatus.ACTIVE) {
                sessionRepository.revoke(session.id)
                refreshTokenRepository.revokeBySession(session.id)
                throw UnauthorizedException(
                    code = "INVALID_SESSION",
                    message = "Session is no longer valid.",
                )
            }
        }

        val accessToken =
            tokenService
                .createAccessToken(
                    employeeId =
                        employee.id,

                    companyId =
                        activeCompanyId,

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