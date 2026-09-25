package com.modules.dev

import com.modules.auth.CredentialsRepository
import com.modules.company.CompanyRepository
import com.modules.employee.EmployeeAccessStatus
import com.modules.employee.EmployeeRepository
import com.security.PasswordHasher

/**
 * EN:
 * Initializes the credentials for the local development administrator.
 *
 * This service is intended exclusively for local/Docker environments.
 *
 * The operation is idempotent:
 * - If the administrator does not have credentials, they are created.
 * - If credentials already exist, the password is NOT changed.
 * - The email is marked as verified so the administrator can sign in.
 * - If access is not ACTIVE, it is activated.
 *
 * ES:
 * Inicializa las credenciales del administrador local de desarrollo.
 *
 * Este servicio está pensado exclusivamente para entornos locales/Docker.
 *
 * La operación es idempotente:
 * - Si el administrador todavía no tiene credenciales, las crea.
 * - Si las credenciales ya existen, NO cambia la contraseña.
 * - Marca el email como verificado para permitir iniciar sesión.
 * - Si el acceso no está ACTIVE, lo activa.
 */
class DevelopmentAdminBootstrapService(
    private val companyRepository: CompanyRepository,
    private val employeeRepository: EmployeeRepository,
    private val credentialsRepository: CredentialsRepository,
    private val passwordHasher: PasswordHasher,
) {

    suspend fun bootstrap(
        tenantCode: String,
        employeeNumber: String,
        password: String,
    ) {
        // EN:
        // Require a minimum password length for the development administrator.
        //
        // ES:
        // Requerimos una longitud mínima para la contraseña del
        // administrador de desarrollo.
        require(password.length >= 12) {
            "DEV_ADMIN_PASSWORD must contain at least 12 characters."
        }

        // EN:
        // Find the company using its tenant code.
        //
        // ES:
        // Buscamos la compañía utilizando su tenant code.
        val company =
            companyRepository.findByTenantCode(
                tenantCode,
            )
                ?: error(
                    "Development bootstrap company not found " +
                            "for tenant code '$tenantCode'.",
                )

        // EN:
        // Find the bootstrap administrator created by the database migration.
        //
        // ES:
        // Buscamos el administrador bootstrap creado por la migración
        // de base de datos.
        val employee =
            employeeRepository.findByEmployeeNumber(
                companyId = company.id,
                employeeNumber = employeeNumber,
            )
                ?: error(
                    "Development bootstrap employee '$employeeNumber' " +
                            "was not found for tenant '$tenantCode'.",
                )

        // EN:
        // Check whether credentials already exist.
        //
        // This prevents Docker restarts from resetting the administrator
        // password every time the backend starts.
        //
        // ES:
        // Revisamos si las credenciales ya existen.
        //
        // Esto evita que reiniciar Docker cambie la contraseña del
        // administrador cada vez que inicia el backend.
        val existingCredentials =
            credentialsRepository.findByEmployeeId(
                employee.id,
            )

        if (existingCredentials == null) {
            // EN:
            // No credentials exist yet, so hash the configured password.
            //
            // ES:
            // Todavía no existen credenciales, así que generamos el hash
            // de la contraseña configurada.
            val passwordHash =
                passwordHasher.hash(
                    password,
                )

            // EN:
            // Store the new administrator credentials.
            //
            // ES:
            // Guardamos las nuevas credenciales del administrador.
            credentialsRepository.create(
                employeeId = employee.id,
                passwordHash = passwordHash,
            )
        }

        // EN:
        // The development administrator must have a verified email in
        // order to use the normal web authentication flow.
        //
        // This is intentionally outside the previous "if" block.
        //
        // That is important because an administrator created during an
        // earlier Docker startup may already have credentials while its
        // email is still unverified.
        //
        // ES:
        // El administrador de desarrollo necesita tener el email
        // verificado para utilizar el flujo normal de autenticación web.
        //
        // Esto está intencionalmente fuera del "if" anterior.
        //
        // Es importante porque un administrador creado durante un inicio
        // anterior de Docker puede ya tener credenciales, pero todavía
        // tener su email sin verificar.
        credentialsRepository.markEmailVerified(
            employeeId = employee.id,
        )

        // EN:
        // Make sure the administrator is allowed to access the system.
        //
        // ES:
        // Nos aseguramos de que el administrador tenga permitido acceder
        // al sistema.
        if (
            employee.accessStatus !=
            EmployeeAccessStatus.ACTIVE
        ) {
            employeeRepository.updateAccessStatus(
                id = employee.id,
                accessStatus =
                    EmployeeAccessStatus.ACTIVE,
            )
        }
    }
}