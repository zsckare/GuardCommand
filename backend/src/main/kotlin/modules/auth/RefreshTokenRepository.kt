package com.modules.auth

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class RefreshTokenRepository {

    suspend fun create(
        sessionId: UUID,
        tokenHash: String,
        expiresAt: OffsetDateTime,
    ): RefreshToken = dbQuery {
        val id = UUID.randomUUID()
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        RefreshTokensTable.insert {
            it[RefreshTokensTable.id] = id
            it[RefreshTokensTable.sessionId] = sessionId
            it[RefreshTokensTable.tokenHash] = tokenHash
            it[RefreshTokensTable.expiresAt] = expiresAt
            it[RefreshTokensTable.usedAt] = null
            it[RefreshTokensTable.revokedAt] = null
            it[RefreshTokensTable.createdAt] = now
        }

        RefreshToken(
            id = id,
            sessionId = sessionId,
            tokenHash = tokenHash,
            expiresAt = expiresAt.toInstant(),
            usedAt = null,
            revokedAt = null,
            createdAt = now.toInstant(),
        )
    }

    suspend fun findByHash(
        tokenHash: String,
    ): RefreshToken? = dbQuery {
        RefreshTokensTable
            .selectAll()
            .where {
                RefreshTokensTable.tokenHash eq tokenHash
            }
            .singleOrNull()
            ?.toRefreshToken()
    }

    suspend fun markUsed(
        id: UUID,
    ): Boolean = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        RefreshTokensTable.update(
            where = {
                (RefreshTokensTable.id eq id) and
                        (RefreshTokensTable.usedAt eq null) and
                        (RefreshTokensTable.revokedAt eq null)
            }
        ) {
            it[usedAt] = now
        } > 0
    }

    suspend fun revoke(
        id: UUID,
    ): Boolean = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        RefreshTokensTable.update(
            where = {
                RefreshTokensTable.id eq id
            }
        ) {
            it[revokedAt] = now
        } > 0
    }

    suspend fun revokeBySession(
        sessionId: UUID,
    ): Int = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        RefreshTokensTable.update(
            where = {
                (RefreshTokensTable.sessionId eq sessionId) and
                        (RefreshTokensTable.revokedAt eq null)
            }
        ) {
            it[revokedAt] = now
        }
    }

    private fun ResultRow.toRefreshToken(): RefreshToken =
        RefreshToken(
            id = this[RefreshTokensTable.id],
            sessionId = this[RefreshTokensTable.sessionId],
            tokenHash = this[RefreshTokensTable.tokenHash],
            expiresAt = this[RefreshTokensTable.expiresAt].toInstant(),
            usedAt = this[RefreshTokensTable.usedAt]?.toInstant(),
            revokedAt = this[RefreshTokensTable.revokedAt]?.toInstant(),
            createdAt = this[RefreshTokensTable.createdAt].toInstant(),
        )
}