package com.modules.branch

import kotlinx.serialization.Serializable

@Serializable
data class CreateBranchRequest(
    val code: String,
    val name: String,
)

@Serializable
data class UpdateBranchRequest(
    val code: String? = null,
    val name: String? = null,
)

@Serializable
data class BranchResponse(
    val id: String,
    val companyId: String,

    val code: String,
    val name: String,
)

fun Branch.toResponse(): BranchResponse =
    BranchResponse(
        id = id.toString(),
        companyId = companyId.toString(),
        code = code,
        name = name,
    )