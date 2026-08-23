package com

import com.common.ApiError
import com.common.ApiErrorResponse
import com.common.ApiException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.callid.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*

fun Application.configureStatusPages() {

    val logger = log

    install(StatusPages) {

        exception<ApiException> { call, cause ->
            call.respond(
                cause.statusCode,
                ApiErrorResponse(
                    error = ApiError(
                        code = cause.errorCode,
                        message = cause.message,
                        requestId = call.callId,
                        details = cause.details
                    )
                )
            )
        }

        exception<BadRequestException> { call, cause ->
            logger.warn(
                "Invalid request body requestId=${call.callId}: ${cause.message}"
            )

            call.respond(
                HttpStatusCode.BadRequest,
                ApiErrorResponse(
                    error = ApiError(
                        code = "INVALID_REQUEST_BODY",
                        message = "The request body is invalid.",
                        requestId = call.callId
                    )
                )
            )
        }

        exception<Throwable> { call, cause ->
            logger.error(
                "Unhandled exception requestId=${call.callId}",
                cause
            )

            call.respond(
                HttpStatusCode.InternalServerError,
                ApiErrorResponse(
                    error = ApiError(
                        code = "INTERNAL_ERROR",
                        message = "An unexpected error occurred.",
                        requestId = call.callId
                    )
                )
            )
        }
    }
}