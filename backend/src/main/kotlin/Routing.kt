package com

import com.common.NotFoundException
import com.modules.company.CompanyRepository
import com.modules.company.CompanyService
import com.modules.company.companyRoutes
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeService
import com.modules.employee.employeeRoutes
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


    routing {
        get("/") {
            call.respondText("Hello, World!")
        }
        get("/json/kotlinx-serialization") {
            call.respond(mapOf("hello" to "world"))
        }

        companyRoutes(companyService)
        employeeRoutes(employeeService)

    }
}