package com.modules.additionalitem

import kotlinx.serialization.Serializable

@Serializable
data class CreateAdditionalItemRequest(
    val name: String,
    val description: String? = null,
)

@Serializable
data class UpdateAdditionalItemRequest(
    val name: String? = null,
    val description: String? = null,
)

@Serializable
data class AdditionalItemResponse(
    val id: String,
    val companyId: String,
    val name: String,
    val description: String?,
)

fun AdditionalItem.toResponse() =
    AdditionalItemResponse(
        id = id.toString(),
        companyId = companyId.toString(),
        name = name,
        description = description,
    )
