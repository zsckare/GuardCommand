package com.modules.authorization


import java.util.UUID

data class Permission(
    val id: UUID,
    val code: String,
    val name: String,
    val description: String?,
    val module: String,
)