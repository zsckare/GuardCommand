package com.modules.dev

import com.common.ValidationException
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

/**
 * Registers development-only data generation routes.
 *
 * Do not register this route when isDevelopment is false.
 */
fun Route.developmentEmployeeSeederRoutes(
    service: DevelopmentEmployeeSeederService,
    isDevelopment: Boolean,
) {

    if (!isDevelopment) {
        return
    }

    route(
        "/api/v1/dev/companies/{companyId}/employees",
    ) {

        /**
         * POST /api/v1/dev/companies/{companyId}/employees/generate
         *
         * No request body is accepted. companyId is the only input.
         */
        post(
            "/generate",
        ) {

            val companyId =
                call.parameters[
                    "companyId"
                ]
                    ?.toUUIDOrNull()
                    ?: throw ValidationException(
                        message =
                            "Invalid company ID.",
                        details =
                            mapOf(
                                "companyId" to
                                        "invalid_format",
                            ),
                    )

            val response =
                service.seed(
                    companyId,
                )

            call.respond(
                HttpStatusCode.Created,
                response,
            )
        }
    }
}

private fun String.toUUIDOrNull(): UUID? =
    try {
        UUID.fromString(
            this,
        )
    } catch (
        _: IllegalArgumentException,
    ) {
        null
    }
