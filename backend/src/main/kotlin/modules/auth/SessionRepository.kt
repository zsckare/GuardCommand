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

class SessionRepository {

    suspend fun create(
        employeeId: UUID,
        expiresAt: OffsetDateTime,
        ipAddress: String?,
        userAgent: String?,
    ): AuthSession = dbQuery {
        val id = UUID.randomUUID()
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        AuthSessionsTable.insert {
            it[AuthSessionsTable.id] = id
            it[AuthSessionsTable.employeeId] = employeeId
            it[AuthSessionsTable.createdAt] = now
            it[AuthSessionsTable.expiresAt] = expiresAt
            it[AuthSessionsTable.lastUsedAt] = now
            it[AuthSessionsTable.revokedAt] = null
            it[AuthSessionsTable.ipAddress] = ipAddress
            it[AuthSessionsTable.userAgent] = userAgent
        }

        AuthSession(
            id = id,
            employeeId = employeeId,
            createdAt = now.toInstant(),
            expiresAt = expiresAt.toInstant(),
            lastUsedAt = now.toInstant(),
            revokedAt = null,
            ipAddress = ipAddress,
            userAgent = userAgent,
        )
    }

    suspend fun findById(
        id: UUID,
    ): AuthSession? = dbQuery {
        AuthSessionsTable
            .selectAll()
            .where {
                AuthSessionsTable.id eq id
            }
            .singleOrNull()
            ?.toAuthSession()
    }

    suspend fun revoke(
        id: UUID,
    ): Boolean = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        AuthSessionsTable.update(
            where = {
                AuthSessionsTable.id eq id
            }
        ) {
            it[revokedAt] = now
        } > 0
    }

    suspend fun revokeAllByEmployeeId(
        employeeId: UUID,
    ): Int = dbQuery {
        val now =
            OffsetDateTime.now(
                ZoneOffset.UTC
            )

        AuthSessionsTable.update(
            where = {
                AuthSessionsTable.employeeId eq
                        employeeId
            }
        ) {
            it[revokedAt] =
                now
        }
    }

    suspend fun updateLastUsed(
        id: UUID,
    ): Boolean = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        AuthSessionsTable.update(
            where = {
                AuthSessionsTable.id eq id
            }
        ) {
            it[lastUsedAt] = now
        } > 0
    }

    private fun ResultRow.toAuthSession(): AuthSession =
        AuthSession(
            id = this[AuthSessionsTable.id],
            employeeId = this[AuthSessionsTable.employeeId],
            createdAt = this[AuthSessionsTable.createdAt].toInstant(),
            expiresAt = this[AuthSessionsTable.expiresAt].toInstant(),
            lastUsedAt = this[AuthSessionsTable.lastUsedAt].toInstant(),
            revokedAt = this[AuthSessionsTable.revokedAt]?.toInstant(),
            ipAddress = this[AuthSessionsTable.ipAddress],
            userAgent = this[AuthSessionsTable.userAgent],
        )
    suspend fun isActive(
        id: UUID,
    ): Boolean = dbQuery {
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        AuthSessionsTable
            .selectAll()
            .where {
                (AuthSessionsTable.id eq id) and
                        (AuthSessionsTable.revokedAt eq null)
            }
            .singleOrNull()
            ?.let { row ->
                row[AuthSessionsTable.expiresAt].isAfter(now)
            }
            ?: false
    }
}