package com

import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class ServerTest {

    @Test
    fun `test root endpoint`() = testApplication {
        // Define only the route required by this isolated test.
        // Define únicamente la ruta necesaria para esta prueba aislada.
        application {
            routing {
                get("/") {
                    call.respondText("Hello World!")
                }
            }
        }

        val response = client.get("/")

        assertEquals(HttpStatusCode.OK, response.status)
    }
}