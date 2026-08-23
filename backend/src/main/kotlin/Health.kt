package com


import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

@Serializable
data class HealthResponse(
    val status: String,
    val service: String
)

fun Application.configureHealth() {
    routing {

        get("/health") {
            call.respond(
                HealthResponse(
                    status = "UP",
                    service = "guard-command-api"
                )
            )
        }

        get("/ready") {
            try {
                transaction {
                    exec("SELECT 1")
                }

                call.respond(
                    HealthResponse(
                        status = "UP",
                        service = "guard-command-api"
                    )
                )
            } catch (exception: Exception) {
                call.respond(
                    HttpStatusCode.ServiceUnavailable,
                    HealthResponse(
                        status = "DOWN",
                        service = "guard-command-api"
                    )
                )
            }
        }
    }
}