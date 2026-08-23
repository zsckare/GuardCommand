package com.common

import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorResponse(
    val error: ApiError
)

@Serializable
data class ApiError(
    val code: String,
    val message: String,
    val requestId: String? = null,
    val details: Map<String, String>? = null
)