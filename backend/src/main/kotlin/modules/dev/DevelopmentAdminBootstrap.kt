package com.modules.dev

import com.modules.auth.CredentialsRepository
import com.modules.company.CompanyRepository
import com.modules.employee.EmployeeRepository
import com.security.Argon2PasswordHasher
import io.ktor.server.application.Application
import io.ktor.server.application.log

/**
 * Configura el bootstrap automático del administrador de desarrollo.
 *
 * Este módulo se ejecuta después de configureDatabase(), por lo que:
 *
 * 1. PostgreSQL ya está conectado.
 * 2. Flyway ya ejecutó las migraciones.
 * 3. PLATFORM-001 ya debe existir gracias al bootstrap de base de datos.
 *
 * El bootstrap solamente se ejecuta cuando DEV_BOOTSTRAP_ENABLED=true.
 */
fun Application.configureDevelopmentAdminBootstrap() {

    val enabled =
        System.getenv(
            "DEV_BOOTSTRAP_ENABLED",
        )
            ?.toBooleanStrictOrNull()
            ?: false

    if (!enabled) {
        log.info(
            "Development admin bootstrap is disabled.",
        )

        return
    }

    val tenantCode =
        System.getenv(
            "DEV_ADMIN_TENANT_CODE",
        )
            ?.takeIf {
                it.isNotBlank()
            }
            ?: "GUARD"

    val employeeNumber =
        System.getenv(
            "DEV_ADMIN_EMPLOYEE_NUMBER",
        )
            ?.takeIf {
                it.isNotBlank()
            }
            ?: "PLATFORM-001"

    val password =
        System.getenv(
            "DEV_ADMIN_PASSWORD",
        )
            ?.takeIf {
                it.isNotBlank()
            }
            ?: error(
                "DEV_ADMIN_PASSWORD must be configured " +
                        "when DEV_BOOTSTRAP_ENABLED=true.",
            )

    val bootstrapService =
        DevelopmentAdminBootstrapService(
            companyRepository =
                CompanyRepository(),

            employeeRepository =
                EmployeeRepository(),

            credentialsRepository =
                CredentialsRepository(),

            passwordHasher =
                Argon2PasswordHasher(),
        )

    kotlinx.coroutines.runBlocking {

        bootstrapService.bootstrap(
            tenantCode = tenantCode,
            employeeNumber = employeeNumber,
            password = password,
        )
    }

    log.info(
        "Development admin bootstrap completed " +
                "for tenant={} employee={}",
        tenantCode,
        employeeNumber,
    )
}