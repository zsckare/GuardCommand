package com

import com.common.NotFoundException
import com.modules.auth.AuthService
import com.modules.auth.CredentialsRepository
import com.modules.auth.CredentialsService
import com.modules.auth.authRoutes
import com.modules.auth.credentialsRoutes
import com.modules.company.CompanyRepository
import com.modules.company.CompanyService
import com.modules.company.companyRoutes
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeService
import com.modules.employee.employeeRoutes
import com.security.Argon2PasswordHasher
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting() {

    val companyRepository = CompanyRepository()
    val companyService = CompanyService(companyRepository)

    val employeeRepository = EmployeeRepository()

    val employeeService = EmployeeService(
        repository = employeeRepository,
        companyRepository = companyRepository,
    )

    val credentialsRepository =
        CredentialsRepository()

    val passwordHasher =
        Argon2PasswordHasher()
    val credentialsService =
        CredentialsService(
            credentialsRepository = credentialsRepository,
            employeeRepository = employeeRepository,
            passwordHasher = passwordHasher,
        )

    val authService =
        AuthService(
            companyRepository = companyRepository,
            employeeRepository = employeeRepository,
            credentialsRepository = credentialsRepository,
            passwordHasher = passwordHasher,
        )


    routing {
        get("/") {
            call.respondText("Hello, World!")
        }
        get("/json/kotlinx-serialization") {
            call.respond(mapOf("hello" to "world"))
        }

        companyRoutes(companyService)
        employeeRoutes(employeeService)
        credentialsRoutes(credentialsService)
        authRoutes(authService)
    }
}