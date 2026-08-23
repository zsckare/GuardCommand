package com.modules.auth

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

object RefreshTokensTable : Table("refresh_tokens") {

    val id = javaUUID("id")

    val sessionId =
        javaUUID("session_id")
            .references(AuthSessionsTable.id)

    val tokenHash =
        varchar("token_hash", 128)

    val expiresAt =
        timestampWithTimeZone("expires_at")

    val usedAt =
        timestampWithTimeZone("used_at")
            .nullable()

    val revokedAt =
        timestampWithTimeZone("revoked_at")
            .nullable()

    val createdAt =
        timestampWithTimeZone("created_at")

    override val primaryKey = PrimaryKey(id)
}