package com

import com.common.NotFoundException
import com.modules.company.CompanyRepository
import com.modules.company.CompanyService
import com.modules.company.companyRoutes
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting() {
    val companyRepository = CompanyRepository()
    val companyService = CompanyService(companyRepository)
    routing {
        get("/") {
            call.respondText("Hello, World!")
        }
        get("/json/kotlinx-serialization") {
            call.respond(mapOf("hello" to "world"))
        }

        companyRoutes(companyService)

    }
}