package com.common

import io.ktor.http.*

open class ApiException(
    val statusCode: HttpStatusCode,
    val errorCode: String,
    override val message: String,
    val details: Map<String, String>? = null
) : RuntimeException(message)

class NotFoundException(
    code: String = "RESOURCE_NOT_FOUND",
    message: String = "The requested resource was not found."
) : ApiException(
    HttpStatusCode.NotFound,
    code,
    message
)

class ValidationException(
    code: String = "VALIDATION_FAILED",
    message: String,
    details: Map<String, String>? = null
) : ApiException(
    HttpStatusCode.UnprocessableEntity,
    code,
    message,
    details
)

class ConflictException(
    code: String,
    message: String
) : ApiException(
    HttpStatusCode.Conflict,
    code,
    message
)

class ForbiddenException(
    code: String = "PERMISSION_DENIED",
    message: String = "You do not have permission to perform this action."
) : ApiException(
    HttpStatusCode.Forbidden,
    code,
    message
)